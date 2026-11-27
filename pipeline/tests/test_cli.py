import sqlite3

from conftest import elite_region, make_nyt, write_region_nyt

from isols_pipeline.__main__ import main
from isols_pipeline.validate import validate_encounter

TIER_DAYS = (("Monday", "A"), ("Wednesday", "O"), ("Thursday", "U"), ("Friday", "I"))


def _args(tmp_path, standard, elite, *extra):
    return [
        "--raw", str(tmp_path / "raw"),
        "--db", str(tmp_path / "out" / "content.db"),
        "--standard-per-tier", str(standard),
        "--elite-per-tier", str(elite),
        "--workers", "1",
        *extra,
    ]


def _write_all_tiers(tmp_path):
    """One standard and one elite source puzzle per tier, with distinct answers."""
    for i, (dow, vowel) in enumerate(TIER_DAYS):
        make_nyt(tmp_path / "raw", date=f"1/{i + 1}/2000", dow=dow, cells={(1, 2): vowel})
        write_region_nyt(tmp_path / "raw", elite_region(i), date=f"2/{i + 1}/2000", dow=dow)


def _encounters(tmp_path):
    conn = sqlite3.connect(tmp_path / "out" / "content.db")
    try:
        encounters = []
        for pid, rows, cols, difficulty, layout in conn.execute(
            "SELECT id, rows, cols, difficulty, layout FROM puzzles ORDER BY id"
        ):
            clues = {"across": [], "down": []}
            for direction, number, row, col, answer, clue in conn.execute(
                "SELECT direction, number, row, col, answer, clue FROM words"
                " WHERE puzzle_id = ? ORDER BY direction, number",
                (pid,),
            ):
                clues[direction].append(
                    {"number": number, "row": row, "col": col, "answer": answer, "clue": clue}
                )
            encounters.append(
                {
                    "puzzle_id": pid,
                    "grid_size": [rows, cols],
                    "difficulty": difficulty,
                    "layout": [list(r) for r in layout.split("\n")],
                    "clues": clues,
                }
            )
        return encounters
    finally:
        conn.close()


def test_meets_every_tier_target_and_writes_bank(tmp_path, capsys):
    _write_all_tiers(tmp_path)
    assert main(_args(tmp_path, 1, 1)) == 0

    encounters = _encounters(tmp_path)
    assert all(validate_encounter(e) == [] for e in encounters)
    sizes = sorted((e["difficulty"], e["grid_size"][0]) for e in encounters)
    assert sizes == [(t, size) for t in (1, 2, 3, 4) for size in (5, 7)]

    conn = sqlite3.connect(tmp_path / "out" / "content.db")
    bank = {a for (a,) in conn.execute("SELECT answer FROM clue_bank")}
    conn.close()
    answers = {c["answer"] for e in encounters for d in ("across", "down") for c in e["clues"][d]}
    assert bank == answers
    assert "tier 1: standard=1/1 elite=1/1 (5x5=1 6x6=0 7x7=1 8x8=0)" in capsys.readouterr().out


def test_unmet_target_returns_1_and_dedupes_identical_slices(tmp_path):
    make_nyt(tmp_path / "raw", date="4/12/1998")
    make_nyt(tmp_path / "raw", date="5/3/1999")
    assert main(_args(tmp_path, 2, 0)) == 1
    # Both puzzles produce the same answer set; only one is emitted.
    assert len(_encounters(tmp_path)) == 1


def test_missing_elite_target_returns_1(tmp_path):
    for i, (dow, vowel) in enumerate(TIER_DAYS):
        make_nyt(tmp_path / "raw", date=f"1/{i + 1}/2000", dow=dow, cells={(1, 2): vowel})
    assert main(_args(tmp_path, 1, 0)) == 0
    assert main(_args(tmp_path, 1, 1)) == 1
    assert len(_encounters(tmp_path)) == 4


def test_stops_scanning_once_targets_are_met(tmp_path, capsys):
    _write_all_tiers(tmp_path)
    assert main(_args(tmp_path, 0, 0)) == 0
    assert capsys.readouterr().out.startswith("scanned=0/8 ")
    assert _encounters(tmp_path) == []


def test_parallel_run_matches_serial(tmp_path):
    _write_all_tiers(tmp_path)
    main(_args(tmp_path, 1, 1))
    serial = _encounters(tmp_path)
    main(_args(tmp_path, 1, 1, "--workers", "2"))
    assert _encounters(tmp_path) == serial


def test_existing_db_is_replaced(tmp_path):
    make_nyt(tmp_path / "raw")
    db = tmp_path / "out" / "content.db"
    db.parent.mkdir()
    db.write_text("not a database")
    main(_args(tmp_path, 1, 0))
    conn = sqlite3.connect(db)
    assert conn.execute("SELECT COUNT(*) FROM puzzles").fetchone() == (1,)
    conn.close()


def test_missing_raw_returns_2(tmp_path):
    assert main(_args(tmp_path, 1, 1)) == 2
