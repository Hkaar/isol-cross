from conftest import make_nyt

from isols_pipeline.nyt import load_puzzle


def test_loads_six_words_with_clues(tmp_path):
    p = load_puzzle(make_nyt(tmp_path))
    assert p is not None
    assert p.source_id == "nyt_1998_04_12"
    assert {(w.direction, w.number, w.answer, w.clue) for w in p.words} == {
        ("across", 1, "CAT", "Feline pet"),
        ("across", 3, "RUN", "Sprint"),
        ("across", 5, "EAT", "Have dinner"),
        ("down", 1, "CAR", "Automobile"),
        ("down", 2, "TREE", "Oak or pine"),
        ("down", 4, "NOT", "In no way"),
    }
    assert not any(w.rebus for w in p.words)


def test_rebus_cell_marks_crossing_words(tmp_path):
    p = load_puzzle(make_nyt(tmp_path, cells={(4, 3): "EA"}))
    rebus = {w.answer for w in p.words if w.rebus}
    assert rebus == {"TREEA", "EAAT"}


def test_html_entities_unescaped(tmp_path):
    p = load_puzzle(make_nyt(tmp_path, clues={("across", 3): "Run &amp; gun"}))
    assert next(w for w in p.words if w.number == 3 and w.direction == "across").clue == "Run & gun"


def test_missing_clue_is_malformed(tmp_path):
    assert load_puzzle(make_nyt(tmp_path, clues={("down", 4): None})) is None


def test_unknown_weekday_is_rejected(tmp_path):
    assert load_puzzle(make_nyt(tmp_path, dow="Funday")) is None


def test_invalid_json_is_malformed(tmp_path):
    path = tmp_path / "bad.json"
    path.write_text("{not json", encoding="utf-8")
    assert load_puzzle(path) is None
