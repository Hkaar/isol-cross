"""content.db writer (spec §5.6): puzzles, words and the clue bank in one SQLite file."""

import sqlite3
from pathlib import Path

SCHEMA_VERSION = 1

_DDL = """
CREATE TABLE puzzles (
    id TEXT PRIMARY KEY,
    source TEXT NOT NULL,
    rows INTEGER NOT NULL,
    cols INTEGER NOT NULL,
    difficulty INTEGER NOT NULL CHECK (difficulty BETWEEN 1 AND 4),
    layout TEXT NOT NULL
);
CREATE TABLE words (
    puzzle_id TEXT NOT NULL REFERENCES puzzles(id),
    direction TEXT NOT NULL CHECK (direction IN ('across', 'down')),
    number INTEGER NOT NULL,
    row INTEGER NOT NULL,
    col INTEGER NOT NULL,
    answer TEXT NOT NULL,
    clue TEXT NOT NULL,
    PRIMARY KEY (puzzle_id, direction, number)
);
CREATE TABLE clue_bank (
    id INTEGER PRIMARY KEY,
    answer TEXT NOT NULL,
    clue TEXT NOT NULL,
    source TEXT NOT NULL,
    uses INTEGER NOT NULL
);
CREATE INDEX puzzles_by_tier ON puzzles(difficulty, rows, cols);
CREATE INDEX clue_bank_by_answer ON clue_bank(answer);
"""


def create(path: Path) -> sqlite3.Connection:
    """Create a fresh content.db at `path` with the schema applied."""
    conn = sqlite3.connect(path)
    conn.executescript(_DDL)
    conn.execute(f"PRAGMA user_version = {SCHEMA_VERSION}")
    return conn


def add_puzzle(conn: sqlite3.Connection, encounter: dict, source: str) -> None:
    rows, cols = encounter["grid_size"]
    layout = "\n".join("".join(row) for row in encounter["layout"])
    conn.execute(
        "INSERT INTO puzzles (id, source, rows, cols, difficulty, layout) VALUES (?, ?, ?, ?, ?, ?)",
        (encounter["puzzle_id"], source, rows, cols, encounter["difficulty"], layout),
    )
    conn.executemany(
        "INSERT INTO words (puzzle_id, direction, number, row, col, answer, clue)"
        " VALUES (?, ?, ?, ?, ?, ?, ?)",
        [
            (encounter["puzzle_id"], direction, w["number"], w["row"], w["col"], w["answer"], w["clue"])
            for direction in ("across", "down")
            for w in encounter["clues"][direction]
        ],
    )


def add_clue_bank(conn: sqlite3.Connection, bank: dict[str, list[dict]]) -> None:
    conn.executemany(
        "INSERT INTO clue_bank (answer, clue, source, uses) VALUES (?, ?, ?, ?)",
        [
            (answer, e["clue"], e["source"], e["count"])
            for answer in sorted(bank)
            for e in bank[answer]
        ],
    )
