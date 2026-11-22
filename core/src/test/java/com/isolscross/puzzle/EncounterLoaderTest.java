package com.isolscross.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EncounterLoaderTest {
    static final String SPEC_JSON = """
            {
              "puzzle_id": "nyt_1998_04_12_sub01",
              "grid_size": [5, 5],
              "difficulty": 1,
              "layout": [
                ["C", "A", "T", "#", "#"],
                ["A", "#", "R", "U", "N"],
                ["R", "#", "E", "#", "O"],
                ["#", "#", "E", "A", "T"],
                ["#", "#", "#", "#", "#"]
              ],
              "clues": {
                "across": [
                  { "number": 1, "row": 0, "col": 0, "answer": "CAT",  "clue": "Feline pet" },
                  { "number": 3, "row": 1, "col": 2, "answer": "RUN",  "clue": "Sprint" },
                  { "number": 5, "row": 3, "col": 2, "answer": "EAT",  "clue": "Have dinner" }
                ],
                "down": [
                  { "number": 1, "row": 0, "col": 0, "answer": "CAR",  "clue": "Automobile" },
                  { "number": 2, "row": 0, "col": 2, "answer": "TREE", "clue": "Oak or pine" },
                  { "number": 4, "row": 1, "col": 4, "answer": "NOT",  "clue": "In no way" }
                ]
              }
            }
            """;

    @Test
    void parsesSpecExample() {
        var e = EncounterLoader.parse(SPEC_JSON);
        assertEquals("nyt_1998_04_12_sub01", e.puzzleId());
        assertEquals(5, e.rows());
        assertEquals(5, e.cols());
        assertEquals(3, e.across().size());
        assertEquals(3, e.down().size());
        assertTrue(e.layout()[1][2].equals("R"));
        assertEquals(1, e.difficulty());
        assertEquals(new ClueEntry(2, 0, 2, "TREE", "Oak or pine"), e.down().get(1));
    }

    @Test
    void missingLayoutThrows() {
        var json = SPEC_JSON.replace("\"layout\"", "\"not_layout\"");
        var ex = assertThrows(IllegalArgumentException.class, () -> EncounterLoader.parse(json));
        assertEquals("Encounter JSON missing field: layout", ex.getMessage());
    }
}
