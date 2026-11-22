from conftest import elite_region, eleven_word_region, five_word_region, write_region_nyt

from isols_pipeline.nyt import load_puzzle
from isols_pipeline.slicer import ELITE, select_slices, size_class, slices_for_puzzle, to_encounter
from isols_pipeline.validate import validate_encounter


def test_elite_slice_found_in_larger_puzzle(tmp_path):
    p = load_puzzle(write_region_nyt(tmp_path, elite_region(), size=11))
    slices = slices_for_puzzle(p)
    assert {(s.size, s.r0, s.c0): len(s.words) for s in slices} == {(7, 1, 1): 8, (8, 1, 1): 8}

    [chosen] = select_slices(slices, 1)
    enc = to_encounter(chosen, 1)
    assert enc["grid_size"] == [7, 7]
    assert enc["layout"] == [list(row) for row in elite_region()]
    assert len(enc["clues"]["across"]) == 4 and len(enc["clues"]["down"]) == 4
    assert validate_encounter(enc) == []


def test_elite_requires_min_words(tmp_path):
    p = load_puzzle(write_region_nyt(tmp_path, five_word_region()))
    assert slices_for_puzzle(p) == []


def test_elite_caps_word_count_and_stays_valid(tmp_path):
    p = load_puzzle(write_region_nyt(tmp_path, eleven_word_region()))
    slices = slices_for_puzzle(p)
    assert {s.size for s in slices} == {7, 8}
    for s in slices:
        sc = size_class(s.size)
        assert sc is ELITE
        assert len(s.words) == ELITE.max_words
        assert validate_encounter(to_encounter(s, 1)) == []
