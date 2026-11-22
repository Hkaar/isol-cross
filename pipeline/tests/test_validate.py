import pytest
from conftest import spec_encounter

from isols_pipeline import validate as v
from isols_pipeline.validate import validate_encounter


def _entry(enc, direction, answer):
    return next(e for e in enc["clues"][direction] if e["answer"] == answer)


def _codes(enc):
    return {issue.code for issue in validate_encounter(enc)}


def test_spec_example_is_valid():
    assert validate_encounter(spec_encounter()) == []


def test_word_out_of_bounds():
    enc = spec_encounter()
    _entry(enc, "across", "CAT")["col"] = 4
    assert v.WORD_OUT_OF_BOUNDS in _codes(enc)


def test_unclued_run():
    enc = spec_encounter()
    enc["clues"]["across"].remove(_entry(enc, "across", "EAT"))
    assert _codes(enc) == {v.UNCLUED_RUN}


def test_bad_numbering():
    enc = spec_encounter()
    _entry(enc, "across", "RUN")["number"] = 4
    assert _codes(enc) == {v.BAD_NUMBERING}


def test_cross_reference():
    enc = spec_encounter()
    _entry(enc, "down", "TREE")["clue"] = "See 1-Across"
    assert _codes(enc) == {v.CROSS_REFERENCE}


def test_multi_letter_cell():
    enc = spec_encounter()
    enc["layout"][1][2] = "TR"
    assert v.MULTI_LETTER_CELL in _codes(enc)


@pytest.mark.parametrize("difficulty", [0, 5])
def test_bad_difficulty(difficulty):
    enc = spec_encounter()
    enc["difficulty"] = difficulty
    assert _codes(enc) == {v.BAD_DIFFICULTY}


def test_answer_mismatch():
    enc = spec_encounter()
    _entry(enc, "across", "CAT")["answer"] = "COT"
    assert _codes(enc) == {v.ANSWER_MISMATCH}


def test_bad_grid_size_stops_early():
    enc = spec_encounter()
    enc["grid_size"] = [6, 6]
    assert [i.code for i in validate_encounter(enc)] == [v.BAD_GRID_SIZE]
