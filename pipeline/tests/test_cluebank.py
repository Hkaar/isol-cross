from conftest import make_nyt

from isols_pipeline.cluebank import build_clue_bank
from isols_pipeline.nyt import load_puzzle


def test_clue_bank_merges_normalized_clues_and_skips_cross_references(tmp_path):
    cat_clues = ["Feline pet", "Feline  pet", "Tom, e.g.", "See 3-Down"]
    puzzles = [
        load_puzzle(make_nyt(tmp_path, date=f"1/{day}/2000", clues={("across", 1): clue}))
        for day, clue in enumerate(cat_clues, start=1)
    ]
    bank = build_clue_bank(puzzles, {"CAT"})
    assert bank == {
        "CAT": [
            {"clue": "Feline pet", "count": 2, "source": "nyt_2000_01_01"},
            {"clue": "Tom, e.g.", "count": 1, "source": "nyt_2000_01_03"},
        ]
    }


def test_max_alternates_truncates(tmp_path):
    puzzles = [
        load_puzzle(make_nyt(tmp_path, date=f"1/{day}/2000", clues={("across", 1): f"Clue {day}"}))
        for day in range(1, 5)
    ]
    assert len(build_clue_bank(puzzles, {"CAT"}, max_alternates=2)["CAT"]) == 2
