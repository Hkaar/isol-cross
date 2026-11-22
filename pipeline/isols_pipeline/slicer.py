"""Sub-grid slicing of source puzzles into encounters (spec §5.1 step 2).

Search: within each box, connected word sets are enumerated exactly once by
growing from a seed through crossing words (each sibling branch forbids the
words taken by earlier siblings). Every source word is a full source run, so a
set's layout has an unclued run exactly when two adjacent parallel words are
both selected without every perpendicular "bridge" word through their adjacent
cells. Those bridges become requirements while growing: a pair whose bridge is
unusable is a conflict, and a branch dies as soon as a required word is
forbidden or the requirements overflow the word limit. The largest valid set
per box wins (first found on ties); a node budget bounds pathological boxes.
"""

from dataclasses import dataclass
from pathlib import Path

from .filters import DOW_TIER, MAX_FLAGGED_PER_SLICE, is_cross_reference, is_flagged
from .grid import BLACK, number_grid
from .nyt import SourcePuzzle, Word, load_puzzle


@dataclass(frozen=True)
class SizeClass:
    name: str
    sizes: tuple[int, ...]
    min_words: int
    max_words: int


STANDARD = SizeClass("standard", (5, 6), 4, 6)
ELITE = SizeClass("elite", (7, 8), 6, 10)
SIZE_CLASSES = (STANDARD, ELITE)
NODE_BUDGET_PER_BOX = 20_000


def size_class(size: int) -> SizeClass:
    return next(sc for sc in SIZE_CLASSES if size in sc.sizes)


@dataclass(frozen=True)
class Slice:
    source: SourcePuzzle
    size: int
    r0: int
    c0: int
    words: tuple[Word, ...]


def _box_layout(words: tuple[Word, ...], size: int, r0: int, c0: int) -> list[list[str]]:
    layout = [[BLACK] * size for _ in range(size)]
    for w in words:
        for (r, c), ch in zip(w.cells, w.answer):
            layout[r - r0][c - c0] = ch
    return layout


class _PuzzleIndex:
    """Per-puzzle lookups shared by every box."""

    def __init__(self, p: SourcePuzzle):
        self.words = p.words
        self.usable = [not w.rebus and not is_cross_reference(w.clue) for w in p.words]
        self.flagged = [is_flagged(w.clue) for w in p.words]
        self.word_at: dict[tuple[str, int, int], int] = {}
        for i, w in enumerate(p.words):
            for cell in w.cells:
                self.word_at[(w.direction, *cell)] = i
        self.crosses: list[set[int]] = [set() for _ in p.words]
        # adjacency[i][j] = bridge word indices for parallel words i, j with adjacent cells.
        self.adjacency: list[dict[int, set[int]]] = [{} for _ in p.words]
        for i, w in enumerate(p.words):
            perp = "down" if w.direction == "across" else "across"
            dr, dc = (1, 0) if w.direction == "across" else (0, 1)
            for r, c in w.cells:
                crossing = self.word_at.get((perp, r, c))
                if crossing is not None:
                    self.crosses[i].add(crossing)
                for nr, nc in ((r + dr, c + dc), (r - dr, c - dc)):
                    other = self.word_at.get((w.direction, nr, nc))
                    if other is not None:
                        bridge = self.word_at[(perp, r, c)]
                        self.adjacency[i].setdefault(other, set()).add(bridge)


def _search_box(
    index: _PuzzleIndex, inside: list[int], size: int, r0: int, c0: int, sc: SizeClass
) -> tuple[int, ...] | None:
    local = {g: k for k, g in enumerate(inside)}
    n = len(inside)
    nbr = [0] * n
    conflict = [0] * n
    require: list[dict[int, int]] = [{} for _ in range(n)]
    flagged = 0
    rows = [0] * n
    cols = [0] * n
    for k, g in enumerate(inside):
        for x in index.crosses[g]:
            if x in local:
                nbr[k] |= 1 << local[x]
        for other, bridges in index.adjacency[g].items():
            if other not in local:
                continue
            if all(b in local for b in bridges):
                mask = 0
                for b in bridges:
                    mask |= 1 << local[b]
                require[k][local[other]] = mask
            else:
                conflict[k] |= 1 << local[other]
        if index.flagged[g]:
            flagged |= 1 << k
        for r, c in index.words[g].cells:
            rows[k] |= 1 << (r - r0)
            cols[k] |= 1 << (c - c0)

    best_mask = 0
    best_size = 0
    nodes = 0
    stop = False

    def complete(s: int, count: int, req: int, row_bits: int, col_bits: int) -> None:
        nonlocal best_mask, best_size, stop
        if count < sc.min_words or count <= best_size or req & ~s:
            return
        if not (row_bits & 1 and col_bits & 1):  # anchored
            return
        if row_bits.bit_length() < size - 1 or col_bits.bit_length() < size - 1:  # filled
            return
        best_mask, best_size = s, count
        if count == sc.max_words:
            stop = True

    def grow(s, count, ext, forbidden, req, flags, row_bits, col_bits):
        nonlocal nodes, stop
        nodes += 1
        if nodes > NODE_BUDGET_PER_BOX:
            stop = True
        complete(s, count, req, row_bits, col_bits)
        if count == sc.max_words:
            return
        while ext and not stop:
            v_bit = ext & -ext
            v = v_bit.bit_length() - 1
            ext ^= v_bit
            if not conflict[v] & s and (flags + (flagged >> v & 1)) <= MAX_FLAGGED_PER_SLICE:
                new_s = s | v_bit
                new_req = req
                for other, mask in require[v].items():
                    if s >> other & 1:
                        new_req |= mask
                if not new_req & forbidden and (new_s | new_req).bit_count() <= sc.max_words:
                    grow(
                        new_s,
                        count + 1,
                        (ext | nbr[v]) & ~new_s & ~forbidden,
                        forbidden,
                        new_req,
                        flags + (flagged >> v & 1),
                        row_bits | rows[v],
                        col_bits | cols[v],
                    )
            forbidden |= v_bit
            if req & forbidden:
                return

    forbidden = 0
    for k in range(n):
        if stop:
            break
        seed = 1 << k
        if (flagged >> k & 1) <= MAX_FLAGGED_PER_SLICE:
            grow(seed, 1, nbr[k] & ~forbidden, forbidden, 0, flagged >> k & 1, rows[k], cols[k])
        forbidden |= seed

    if best_size == 0:
        return None
    return tuple(inside[k] for k in range(n) if best_mask >> k & 1)


def slices_for_puzzle(
    p: SourcePuzzle, classes: tuple[SizeClass, ...] = SIZE_CLASSES
) -> list[Slice]:
    """At most one candidate slice per box position, preferring more words."""
    index = _PuzzleIndex(p)
    out: list[Slice] = []
    for sc in classes:
        for size in sc.sizes:
            for r0 in range(p.rows - size + 1):
                for c0 in range(p.cols - size + 1):
                    inside = {
                        i
                        for i, w in enumerate(p.words)
                        if index.usable[i]
                        and r0 <= w.row
                        and c0 <= w.col
                        and w.cells[-1][0] < r0 + size
                        and w.cells[-1][1] < c0 + size
                    }
                    crossing = sorted(i for i in inside if index.crosses[i] & inside)
                    if len(crossing) < sc.min_words:
                        continue
                    found = _search_box(index, crossing, size, r0, c0, sc)
                    if found is not None:
                        out.append(Slice(p, size, r0, c0, tuple(p.words[i] for i in found)))
    return out


def load_and_slice(path: Path) -> tuple[SourcePuzzle | None, list[Slice]]:
    """Worker entry point; lives outside __main__ so pool workers can unpickle it."""
    puzzle = load_puzzle(path)
    return puzzle, [] if puzzle is None else slices_for_puzzle(puzzle)


def select_slices(candidates: list[Slice], per_puzzle: int, wanted=lambda s: True) -> list[Slice]:
    """Up to per_puzzle slices per size class with pairwise disjoint words, elite first."""
    ordered = sorted(
        candidates,
        key=lambda s: (-size_class(s.size).min_words, -len(s.words), s.size, s.r0, s.c0),
    )
    chosen: list[Slice] = []
    taken: dict[str, int] = {}
    used: set[Word] = set()
    for s in ordered:
        name = size_class(s.size).name
        if taken.get(name, 0) >= per_puzzle or not used.isdisjoint(s.words) or not wanted(s):
            continue
        chosen.append(s)
        taken[name] = taken.get(name, 0) + 1
        used.update(s.words)
    return chosen


def to_encounter(s: Slice, index: int) -> dict:
    layout = _box_layout(s.words, s.size, s.r0, s.c0)
    numbers = number_grid(layout)
    clues: dict[str, list[dict]] = {"across": [], "down": []}
    for w in s.words:
        row, col = w.row - s.r0, w.col - s.c0
        clues[w.direction].append(
            {
                "number": numbers[(row, col)],
                "row": row,
                "col": col,
                "answer": w.answer,
                "clue": w.clue,
            }
        )
    for entries in clues.values():
        entries.sort(key=lambda e: e["number"])
    return {
        "puzzle_id": f"{s.source.source_id}_sub{index:02d}",
        "grid_size": [s.size, s.size],
        "difficulty": DOW_TIER[s.source.dow],
        "layout": layout,
        "clues": clues,
    }
