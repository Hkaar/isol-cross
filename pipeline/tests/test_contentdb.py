import sqlite3

import pytest
from conftest import spec_encounter

from isols_pipeline import contentdb


@pytest.fixture
def conn(tmp_path):
    c = contentdb.create(tmp_path / "content.db")
    yield c
    c.close()


def test_schema_and_version(conn):
    assert conn.execute("PRAGMA user_version").fetchone() == (1,)
    tables = {n for (n,) in conn.execute("SELECT name FROM sqlite_master WHERE type='table'")}
    assert {"puzzles", "words", "clue_bank"} <= tables
    for table, index in (("puzzles", "puzzles_by_tier"), ("clue_bank", "clue_bank_by_answer")):
        assert index in {row[1] for row in conn.execute(f"PRAGMA index_list({table})")}


def test_add_puzzle_round_trips_layout_and_words(conn):
    contentdb.add_puzzle(conn, spec_encounter(), "nyt_1998_04_12")
    layout, rows, cols, source = conn.execute(
        "SELECT layout, rows, cols, source FROM puzzles"
    ).fetchone()
    assert layout == "CAT##\nA#RUN\nR#E#O\n##EAT\n#####"
    assert (rows, cols, source) == (5, 5, "nyt_1998_04_12")
    assert conn.execute("SELECT COUNT(*) FROM words").fetchone() == (6,)
    assert conn.execute(
        "SELECT direction, row, col, answer FROM words WHERE number = 3"
    ).fetchone() == ("across", 1, 2, "RUN")


def test_difficulty_out_of_range_is_rejected(conn):
    encounter = spec_encounter()
    encounter["difficulty"] = 5
    with pytest.raises(sqlite3.IntegrityError):
        contentdb.add_puzzle(conn, encounter, "nyt_1998_04_12")


def test_clue_bank_rows(conn):
    contentdb.add_clue_bank(
        conn, {"CAT": [{"clue": "Feline pet", "count": 2, "source": "nyt_2000_01_01"}]}
    )
    assert conn.execute("SELECT answer, clue, source, uses FROM clue_bank").fetchall() == [
        ("CAT", "Feline pet", "nyt_2000_01_01", 2)
    ]
