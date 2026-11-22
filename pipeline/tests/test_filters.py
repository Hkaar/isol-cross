import pytest

from isols_pipeline.filters import DOW_TIER, is_cross_reference, is_flagged


@pytest.mark.parametrize(
    "dow,tier",
    [
        ("Monday", 1),
        ("Tuesday", 1),
        ("Wednesday", 2),
        ("Thursday", 3),
        ("Sunday", 3),
        ("Friday", 4),
        ("Saturday", 4),
    ],
)
def test_dow_tier(dow, tier):
    assert DOW_TIER[dow] == tier


def test_dow_tier_covers_exactly_the_week():
    assert len(DOW_TIER) == 7


@pytest.mark.parametrize("clue", ["See 14-Across", "With 5 Down, a pair", "*Theme entry"])
def test_cross_reference_detected(clue):
    assert is_cross_reference(clue)


@pytest.mark.parametrize("clue", ["Feline pet", "___ Mio"])
def test_plain_clue_is_not_cross_reference(clue):
    assert not is_cross_reference(clue)


@pytest.mark.parametrize("clue", ["Actress Scala", "Norms: Abbr."])
def test_flagged(clue):
    assert is_flagged(clue)


def test_plain_clue_not_flagged():
    assert not is_flagged("Feline pet")
