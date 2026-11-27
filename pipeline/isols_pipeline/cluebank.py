"""Clue bank keyed by answer, for Clue Reroll (spec §5.1 step 3)."""

from collections import Counter
from collections.abc import Iterable

from .filters import is_cross_reference
from .nyt import SourcePuzzle


def build_clue_bank(
    puzzles: Iterable[SourcePuzzle], answers: set[str], max_alternates: int = 10
) -> dict[str, list[dict]]:
    counts: Counter[tuple[str, str]] = Counter()
    first_text: dict[tuple[str, str], str] = {}
    first_source: dict[tuple[str, str], str] = {}
    for p in puzzles:
        for w in p.words:
            if w.rebus or w.answer not in answers or is_cross_reference(w.clue):
                continue
            text = " ".join(w.clue.split())
            key = (w.answer, text.casefold())
            counts[key] += 1
            first_text.setdefault(key, text)
            first_source.setdefault(key, p.source_id)

    grouped: dict[str, list[dict]] = {}
    for (answer, folded), n in counts.items():
        key = (answer, folded)
        grouped.setdefault(answer, []).append(
            {"clue": first_text[key], "count": n, "source": first_source[key]}
        )
    return {
        answer: sorted(grouped[answer], key=lambda e: (-e["count"], len(e["clue"]), e["clue"]))[
            :max_alternates
        ]
        for answer in sorted(grouped)
    }
