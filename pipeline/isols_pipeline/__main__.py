"""CLI: slice raw NYT puzzles into encounter JSON and build the clue bank.

Run from pipeline/: uv run python -m isols_pipeline
"""

import argparse
import json
import multiprocessing
import os
import random
import sys
from collections.abc import Callable, Iterable, Iterator
from contextlib import contextmanager
from pathlib import Path

from .cluebank import build_clue_bank
from .filters import DOW_TIER
from .nyt import load_puzzle
from .slicer import (
    ELITE,
    SIZE_CLASSES,
    STANDARD,
    Slice,
    load_and_slice,
    select_slices,
    size_class,
    to_encounter,
)
from .validate import validate_encounter

RAW_REPO = "https://github.com/doshea/nyt_crosswords.git"
CHUNKSIZE = 8


@contextmanager
def _mapper(workers: int) -> Iterator[Callable[[Callable, Iterable], Iterable]]:
    if workers <= 1:
        yield map
        return
    with multiprocessing.Pool(workers) as pool:
        yield lambda fn, items: pool.imap(fn, items, chunksize=CHUNKSIZE)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="isols_pipeline", description=__doc__)
    parser.add_argument("--raw", type=Path, default=Path("../data/raw/nyt_crosswords"))
    parser.add_argument("--out", type=Path, default=Path("../assets/data/encounters"))
    parser.add_argument("--bank", type=Path, default=Path("../assets/data/clue_bank.json"))
    parser.add_argument("--standard-per-tier", type=int, default=200)
    parser.add_argument("--elite-per-tier", type=int, default=50)
    parser.add_argument("--per-puzzle", type=int, default=1)
    parser.add_argument("--seed", type=int, default=1)
    parser.add_argument("--workers", type=int, default=os.cpu_count() or 1)
    args = parser.parse_args(argv)

    if not args.raw.is_dir():
        print(f"raw data not found at {args.raw}; clone {RAW_REPO} there", file=sys.stderr)
        return 2

    files = sorted(args.raw.rglob("*.json"))
    random.Random(args.seed).shuffle(files)

    args.out.mkdir(parents=True, exist_ok=True)
    for stale in args.out.glob("*.json"):
        stale.unlink()

    tiers = sorted(set(DOW_TIER.values()))
    targets = {STANDARD.name: args.standard_per_tier, ELITE.name: args.elite_per_tier}
    written = {(t, sc.name): 0 for t in tiers for sc in SIZE_CLASSES}
    by_size = {(t, size): 0 for t in tiers for sc in SIZE_CLASSES for size in sc.sizes}
    scanned = malformed = 0
    emitted_answers: set[tuple[str, ...]] = set()
    used_answers: set[str] = set()

    def answer_key(s: Slice) -> tuple[str, ...]:
        return tuple(sorted(w.answer for w in s.words))

    def wanted(s: Slice) -> bool:
        key = (DOW_TIER[s.source.dow], size_class(s.size).name)
        return written[key] < targets[key[1]] and answer_key(s) not in emitted_answers

    def targets_met() -> bool:
        return all(n >= targets[name] for (_, name), n in written.items())

    with _mapper(args.workers) as mapper:
        for puzzle, candidates in mapper(load_and_slice, files):
            if targets_met():
                break
            scanned += 1
            if puzzle is None:
                malformed += 1
                continue
            index = 0
            for s in select_slices(candidates, args.per_puzzle, wanted):
                answers = answer_key(s)
                if answers in emitted_answers:
                    continue
                encounter = to_encounter(s, index + 1)
                issues = validate_encounter(encounter)
                if issues:
                    codes = ",".join(issue.code for issue in issues)
                    print(f"warning: skipping {encounter['puzzle_id']}: {codes}", file=sys.stderr)
                    continue
                emitted_answers.add(answers)
                used_answers.update(answers)
                target = args.out / f"{encounter['puzzle_id']}.json"
                target.write_text(json.dumps(encounter, indent=2) + "\n", encoding="utf-8")
                index += 1
                tier = encounter["difficulty"]
                written[(tier, size_class(s.size).name)] += 1
                by_size[(tier, s.size)] += 1

    with _mapper(args.workers) as mapper:
        puzzles = (p for p in mapper(load_puzzle, files) if p is not None)
        bank = build_clue_bank(puzzles, used_answers)
    args.bank.parent.mkdir(parents=True, exist_ok=True)
    args.bank.write_text(json.dumps(bank, indent=2) + "\n", encoding="utf-8")

    total = sum(written.values())
    print(f"scanned={scanned}/{len(files)} malformed={malformed} written={total} bank={len(bank)}")
    for t in tiers:
        classes = " ".join(
            f"{sc.name}={written[(t, sc.name)]}/{targets[sc.name]}" for sc in SIZE_CLASSES
        )
        sizes = " ".join(
            f"{size}x{size}={by_size[(t, size)]}" for sc in SIZE_CLASSES for size in sc.sizes
        )
        print(f"tier {t}: {classes} ({sizes})")
    return 0 if targets_met() else 1


if __name__ == "__main__":
    raise SystemExit(main())
