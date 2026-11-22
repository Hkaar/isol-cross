from conftest import SPEC_LAYOUT

from isols_pipeline.grid import Run, find_runs, number_grid


def test_number_grid_matches_spec_example():
    assert number_grid(SPEC_LAYOUT) == {(0, 0): 1, (0, 2): 2, (1, 2): 3, (1, 4): 4, (3, 2): 5}


def test_find_runs_returns_the_six_spec_words():
    assert find_runs(SPEC_LAYOUT) == [
        Run("across", 0, 0, 3),
        Run("across", 1, 2, 3),
        Run("across", 3, 2, 3),
        Run("down", 0, 0, 3),
        Run("down", 0, 2, 4),
        Run("down", 1, 4, 3),
    ]
