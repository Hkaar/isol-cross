"""Clue content filters and difficulty tiers (spec §5.1 step 1 and step 2.5)."""

import re

DOW_TIER = {
    "Monday": 1,
    "Tuesday": 1,
    "Wednesday": 2,
    "Thursday": 3,
    "Sunday": 3,
    "Friday": 4,
    "Saturday": 4,
}

# Mirrored byte-for-byte by EncounterValidator.CROSS_REF in core (Java).
CROSS_REF_RE = re.compile(
    r"\b\d+\s*-?\s*(?:across|down)\b|^see\b|\bstarred\b|\bcircled\b|\bshaded\b|\btheme\b|\bthis puzzle\b",
    re.IGNORECASE,
)

_TOKEN_RE = re.compile(r"[A-Za-z][A-Za-z'.-]*")
_PROPER_RE = re.compile(r"^[A-Z][a-z]")
_ABBR_RE = re.compile(r"\babbr\b|\bfor short\b|\binits?\b", re.IGNORECASE)

MAX_FLAGGED_PER_SLICE = 1


def is_cross_reference(clue: str) -> bool:
    s = clue.strip()
    return s.startswith("*") or CROSS_REF_RE.search(s) is not None


def is_flagged(clue: str) -> bool:
    """Proper-noun / abbreviation heuristic; also stands in for US-centric trivia."""
    tokens = _TOKEN_RE.findall(clue)
    proper = any(_PROPER_RE.match(t) for t in tokens[1:])
    abbr = _ABBR_RE.search(clue) is not None
    return proper or abbr
