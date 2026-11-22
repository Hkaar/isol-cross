"""Encounter validity checks (spec §1.4 criterion 3). Codes are shared with core's EncounterValidator."""

import re
from dataclasses import dataclass

from .filters import is_cross_reference
from .grid import BLACK, find_runs, number_grid, run_cells

BAD_GRID_SIZE = "BAD_GRID_SIZE"
BAD_DIFFICULTY = "BAD_DIFFICULTY"
MULTI_LETTER_CELL = "MULTI_LETTER_CELL"
WORD_OUT_OF_BOUNDS = "WORD_OUT_OF_BOUNDS"
ANSWER_MISMATCH = "ANSWER_MISMATCH"
UNCLUED_RUN = "UNCLUED_RUN"
CLUE_WITHOUT_RUN = "CLUE_WITHOUT_RUN"
BAD_NUMBERING = "BAD_NUMBERING"
CROSS_REFERENCE = "CROSS_REFERENCE"

_LETTER_RE = re.compile(r"^[A-Z]$")


@dataclass(frozen=True)
class Issue:
    code: str
    message: str


def validate_encounter(enc: dict) -> list[Issue]:
    layout = enc["layout"]
    rows, cols = enc["grid_size"]
    if len(layout) != rows or any(len(row) != cols for row in layout):
        return [Issue(BAD_GRID_SIZE, f"grid_size {[rows, cols]} does not match layout")]

    issues: list[Issue] = []
    for r, row in enumerate(layout):
        for c, cell in enumerate(row):
            if cell != BLACK and _LETTER_RE.match(cell) is None:
                issues.append(Issue(MULTI_LETTER_CELL, f"cell ({r},{c}) holds {cell!r}"))

    difficulty = enc["difficulty"]
    if not isinstance(difficulty, int) or isinstance(difficulty, bool) or not 1 <= difficulty <= 4:
        issues.append(Issue(BAD_DIFFICULTY, f"difficulty {difficulty!r} not in 1-4"))

    runs = {(run.direction, run.row, run.col, run.length) for run in find_runs(layout)}
    numbers = number_grid(layout)
    clued: set[tuple[str, int, int, int]] = set()
    for direction in ("across", "down"):
        for entry in enc["clues"][direction]:
            r, c, answer = entry["row"], entry["col"], entry["answer"]
            label = f"{entry['number']}-{direction} {answer}"
            cells = run_cells(direction, r, c, len(answer))
            if any(not (0 <= cr < rows and 0 <= cc < cols) for cr, cc in cells):
                issues.append(Issue(WORD_OUT_OF_BOUNDS, f"{label} leaves the grid"))
                continue
            key = (direction, r, c, len(answer))
            clued.add(key)
            letters = "".join(layout[cr][cc] for cr, cc in cells)
            if letters != answer:
                issues.append(Issue(ANSWER_MISMATCH, f"{label}: layout reads {letters}"))
            if key not in runs:
                issues.append(Issue(CLUE_WITHOUT_RUN, f"{label} is not a maximal run"))
            if numbers.get((r, c)) != entry["number"]:
                issues.append(
                    Issue(BAD_NUMBERING, f"{label}: expected number {numbers.get((r, c))}")
                )
            if is_cross_reference(entry["clue"]):
                issues.append(Issue(CROSS_REFERENCE, f"{label}: {entry['clue']!r}"))

    for run in find_runs(layout):
        if (run.direction, run.row, run.col, run.length) not in clued:
            issues.append(
                Issue(
                    UNCLUED_RUN,
                    f"{run.direction} run at ({run.row},{run.col}) length {run.length} has no clue",
                )
            )
    return issues
