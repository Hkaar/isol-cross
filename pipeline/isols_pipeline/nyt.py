"""Loader for raw puzzles from github.com/doshea/nyt_crosswords."""

import html
import json
import re
from dataclasses import dataclass
from pathlib import Path

from .filters import DOW_TIER
from .grid import BLACK, find_runs, run_cells

_CLUE_RE = re.compile(r"^(\d+)\.\s*(.*)$", re.DOTALL)
_SINGLE_LETTER_RE = re.compile(r"^[A-Z]$")


@dataclass(frozen=True)
class Word:
    direction: str
    row: int
    col: int
    length: int
    answer: str
    clue: str
    number: int
    rebus: bool

    @property
    def cells(self) -> tuple[tuple[int, int], ...]:
        return run_cells(self.direction, self.row, self.col, self.length)


@dataclass(frozen=True)
class SourcePuzzle:
    source_id: str
    dow: str
    rows: int
    cols: int
    cells: list[list[str | None]]  # None = black
    words: list[Word]


def _parse_clues(entries: list[str]) -> dict[int, str]:
    out: dict[int, str] = {}
    for entry in entries:
        m = _CLUE_RE.match(entry)
        if m is None:
            raise ValueError(f"bad clue entry: {entry!r}")
        out[int(m.group(1))] = html.unescape(m.group(2)).strip()
    return out


def load_puzzle(path: Path) -> SourcePuzzle | None:
    """Parse one raw puzzle; None if it is malformed or has an unknown weekday."""
    try:
        data = json.loads(Path(path).read_text(encoding="utf-8"))
        rows = int(data["size"]["rows"])
        cols = int(data["size"]["cols"])
        grid = data["grid"]
        gridnums = data["gridnums"]
        dow = data["dow"]
        month, day, year = (int(x) for x in data["date"].split("/"))
        clues = {
            "across": _parse_clues(data["clues"]["across"]),
            "down": _parse_clues(data["clues"]["down"]),
        }
    except (KeyError, TypeError, ValueError, json.JSONDecodeError, UnicodeDecodeError):
        return None
    if dow not in DOW_TIER or len(grid) != rows * cols or len(gridnums) != rows * cols:
        return None

    cells: list[list[str | None]] = []
    for r in range(rows):
        row_cells: list[str | None] = []
        for c in range(cols):
            value = grid[r * cols + c]
            if not isinstance(value, str) or value == "":
                return None
            row_cells.append(None if value == "." else value.upper())
        cells.append(row_cells)

    layout = [[BLACK if v is None else v for v in row] for row in cells]
    words: list[Word] = []
    for run in find_runs(layout):
        number = gridnums[run.row * cols + run.col]
        if not number:
            return None
        clue = clues[run.direction].get(number)
        if clue is None:
            return None
        parts = [cells[r][c] for r, c in run_cells(run.direction, run.row, run.col, run.length)]
        words.append(
            Word(
                direction=run.direction,
                row=run.row,
                col=run.col,
                length=run.length,
                answer="".join(parts),
                clue=clue,
                number=number,
                rebus=any(_SINGLE_LETTER_RE.match(p) is None for p in parts),
            )
        )

    return SourcePuzzle(
        source_id=f"nyt_{year}_{month:02d}_{day:02d}",
        dow=dow,
        rows=rows,
        cols=cols,
        cells=cells,
        words=words,
    )
