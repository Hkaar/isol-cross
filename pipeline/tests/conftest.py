"""Synthetic fixtures built from the spec §5.2 example. Tests never read data/raw."""

import copy
import json
from pathlib import Path

from isols_pipeline.grid import find_runs, number_grid

SPEC_LAYOUT = [
    ["C", "A", "T", "#", "#"],
    ["A", "#", "R", "U", "N"],
    ["R", "#", "E", "#", "O"],
    ["#", "#", "E", "A", "T"],
    ["#", "#", "#", "#", "#"],
]

SPEC_ENCOUNTER = {
    "puzzle_id": "nyt_1998_04_12_sub01",
    "grid_size": [5, 5],
    "difficulty": 1,
    "layout": SPEC_LAYOUT,
    "clues": {
        "across": [
            {"number": 1, "row": 0, "col": 0, "answer": "CAT", "clue": "Feline pet"},
            {"number": 3, "row": 1, "col": 2, "answer": "RUN", "clue": "Sprint"},
            {"number": 5, "row": 3, "col": 2, "answer": "EAT", "clue": "Have dinner"},
        ],
        "down": [
            {"number": 1, "row": 0, "col": 0, "answer": "CAR", "clue": "Automobile"},
            {"number": 2, "row": 0, "col": 2, "answer": "TREE", "clue": "Oak or pine"},
            {"number": 4, "row": 1, "col": 4, "answer": "NOT", "clue": "In no way"},
        ],
    },
}

SIZE = 7
OFFSET = 1
# Spec numbering (layout coords) -> shifted by OFFSET in the source grid.
_SPEC_NUMBERS = {(0, 0): 1, (0, 2): 2, (1, 2): 3, (1, 4): 4, (3, 2): 5}


def spec_encounter() -> dict:
    return copy.deepcopy(SPEC_ENCOUNTER)


def make_nyt(
    root: Path,
    date: str = "4/12/1998",
    dow: str = "Monday",
    cells: dict[tuple[int, int], str] | None = None,
    clues: dict[tuple[str, int], str | None] | None = None,
) -> Path:
    """Write a NYT-format 7x7 puzzle with SPEC_LAYOUT at (1,1); return its path.

    `cells` overrides source cells by (row, col); `clues` overrides clue text by
    (direction, number), where None removes the clue.
    """
    grid = ["."] * (SIZE * SIZE)
    gridnums = [0] * (SIZE * SIZE)
    for r, row in enumerate(SPEC_LAYOUT):
        for c, ch in enumerate(row):
            if ch != "#":
                grid[(r + OFFSET) * SIZE + c + OFFSET] = ch
    for (r, c), n in _SPEC_NUMBERS.items():
        gridnums[(r + OFFSET) * SIZE + c + OFFSET] = n
    for (r, c), value in (cells or {}).items():
        grid[r * SIZE + c] = value

    texts = {
        (direction, e["number"]): e["clue"]
        for direction in ("across", "down")
        for e in SPEC_ENCOUNTER["clues"][direction]
    }
    texts.update(clues or {})
    clue_lists = {
        direction: [
            f"{n}. {text}"
            for (d, n), text in sorted(texts.items(), key=lambda kv: kv[0][1])
            if d == direction and text is not None
        ]
        for direction in ("across", "down")
    }

    month, day, year = (int(x) for x in date.split("/"))
    path = root / f"{year}" / f"{month:02d}" / f"{day:02d}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    data = {
        "size": {"rows": SIZE, "cols": SIZE},
        "grid": grid,
        "gridnums": gridnums,
        "clues": clue_lists,
        "answers": {"across": [], "down": []},
        "dow": dow,
        "date": date,
    }
    path.write_text(json.dumps(data), encoding="utf-8")
    return path


def _lattice(letter_shift: int, across_rows, down_cols) -> list[str]:
    """7x7 region of full-length across rows and down columns ("#" elsewhere)."""
    lit = {(r, c) for r in across_rows for c in range(7)}
    lit |= {(r, c) for c in down_cols for r in range(7)}
    return [
        "".join(chr(65 + (r * 7 + c + letter_shift) % 26) if (r, c) in lit else "#" for c in range(7))
        for r in range(7)
    ]


def elite_region(letter_shift: int = 0) -> list[str]:
    """8 words of length 7: across rows 0,2,4,6 and down columns 0,2,4,6."""
    return _lattice(letter_shift, (0, 2, 4, 6), (0, 2, 4, 6))


def five_word_region() -> list[str]:
    """Across rows 0,3,6 and down columns 0,6: one word short of an elite slice."""
    return _lattice(0, (0, 3, 6), (0, 6))


def eleven_word_region() -> list[str]:
    """Across rows 0,2,4,6; down column 0; down columns 2,4,6 split by black row 3."""
    rows = _lattice(0, (0, 2, 4, 6), (0, 2, 4, 6))
    rows[3] = rows[3][0] + "#" * 6
    return rows


def write_region_nyt(
    root: Path, region: list[str], size: int = 9, date: str = "6/1/2001", dow: str = "Monday"
) -> Path:
    """Write a NYT-format size x size puzzle with `region` ("#" = black) at (1,1)."""
    layout = [["#"] * size for _ in range(size)]
    for r, row in enumerate(region):
        for c, ch in enumerate(row):
            layout[r + 1][c + 1] = ch
    numbers = number_grid(layout)
    clue_lists: dict[str, list[str]] = {"across": [], "down": []}
    for run in find_runs(layout):
        n = numbers[(run.row, run.col)]
        clue_lists[run.direction].append(f"{n}. synthetic entry {run.direction} {n}")
    for entries in clue_lists.values():
        entries.sort(key=lambda e: int(e.split(".")[0]))

    month, day, year = (int(x) for x in date.split("/"))
    path = root / f"{year}" / f"{month:02d}" / f"{day:02d}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    data = {
        "size": {"rows": size, "cols": size},
        "grid": ["." if ch == "#" else ch for row in layout for ch in row],
        "gridnums": [numbers.get((r, c), 0) for r in range(size) for c in range(size)],
        "clues": clue_lists,
        "answers": {"across": [], "down": []},
        "dow": dow,
        "date": date,
    }
    path.write_text(json.dumps(data), encoding="utf-8")
    return path
