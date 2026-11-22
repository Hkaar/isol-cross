"""Pure geometry helpers on a crossword layout (rows of cells, "#" = black)."""

from dataclasses import dataclass

BLACK = "#"


@dataclass(frozen=True)
class Run:
    direction: str  # "across" or "down"
    row: int
    col: int
    length: int


def find_runs(layout: list[list[str]]) -> list[Run]:
    """Every maximal horizontal/vertical run of 2+ non-black cells.

    Across runs first, then down runs, each in row-major order of their start cell.
    """
    rows = len(layout)
    cols = len(layout[0]) if rows else 0
    across: list[Run] = []
    down: list[Run] = []
    for r in range(rows):
        for c in range(cols):
            if layout[r][c] == BLACK:
                continue
            if c == 0 or layout[r][c - 1] == BLACK:
                end = c
                while end < cols and layout[r][end] != BLACK:
                    end += 1
                if end - c >= 2:
                    across.append(Run("across", r, c, end - c))
            if r == 0 or layout[r - 1][c] == BLACK:
                end = r
                while end < rows and layout[end][c] != BLACK:
                    end += 1
                if end - r >= 2:
                    down.append(Run("down", r, c, end - r))
    return across + down


def number_grid(layout: list[list[str]]) -> dict[tuple[int, int], int]:
    """Standard crossword numbering: start cells of 2+ runs, row-major from 1."""
    starts = {(run.row, run.col) for run in find_runs(layout)}
    numbers: dict[tuple[int, int], int] = {}
    for r in range(len(layout)):
        for c in range(len(layout[r])):
            if (r, c) in starts:
                numbers[(r, c)] = len(numbers) + 1
    return numbers


def run_cells(direction: str, row: int, col: int, length: int) -> tuple[tuple[int, int], ...]:
    if direction == "across":
        return tuple((row, col + i) for i in range(length))
    return tuple((row + i, col) for i in range(length))
