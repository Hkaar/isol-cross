from conftest import SPEC_ENCOUNTER, SPEC_LAYOUT, make_nyt

from isols_pipeline.nyt import load_puzzle
from isols_pipeline.slicer import select_slices, slices_for_puzzle, to_encounter
from isols_pipeline.validate import validate_encounter


def test_fixture_yields_the_spec_slice(tmp_path):
    slices = slices_for_puzzle(load_puzzle(make_nyt(tmp_path)))
    assert [(s.size, s.r0, s.c0) for s in slices] == [(5, 1, 1)]

    enc = to_encounter(slices[0], 1)
    assert enc["puzzle_id"] == "nyt_1998_04_12_sub01"
    assert enc["grid_size"] == [5, 5]
    assert enc["difficulty"] == 1
    assert enc["layout"] == SPEC_LAYOUT
    assert enc["clues"] == SPEC_ENCOUNTER["clues"]
    assert list(enc) == ["puzzle_id", "grid_size", "difficulty", "layout", "clues"]
    assert list(enc["clues"]["across"][0]) == ["number", "row", "col", "answer", "clue"]
    assert validate_encounter(enc) == []


def test_difficulty_follows_weekday(tmp_path):
    p = load_puzzle(make_nyt(tmp_path, dow="Saturday"))
    assert to_encounter(select_slices(slices_for_puzzle(p), 1)[0], 1)["difficulty"] == 4


def test_rebus_drops_words_and_leaves_no_valid_slice(tmp_path):
    # (4,3) is TREE's last cell and EAT's first; without TREE the T/R column
    # would be an unclued run.
    p = load_puzzle(make_nyt(tmp_path, cells={(4, 3): "EA"}))
    assert slices_for_puzzle(p) == []


def test_cross_reference_clue_excludes_word(tmp_path):
    p = load_puzzle(make_nyt(tmp_path, clues={("down", 2): "See 1-Across"}))
    assert slices_for_puzzle(p) == []


def test_two_flagged_clues_exceed_budget(tmp_path):
    p = load_puzzle(
        make_nyt(
            tmp_path,
            clues={("across", 1): "Pet of Garfield's owner", ("down", 1): "Product of Ford"},
        )
    )
    slices = slices_for_puzzle(p)
    # The full six-word slice is over budget; any accepted slice keeps at most one flag.
    assert all(len(s.words) < 6 for s in slices)
    for s in slices:
        assert validate_encounter(to_encounter(s, 1)) == []
