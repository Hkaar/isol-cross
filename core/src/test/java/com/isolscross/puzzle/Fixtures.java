package com.isolscross.puzzle;

import java.util.List;

public final class Fixtures {
    private Fixtures() {}

    /** The spec §5.2 example (CAT/RUN/EAT across, CAR/TREE/NOT down). */
    public static Encounter spec() {
        return EncounterLoader.parse(EncounterLoaderTest.SPEC_JSON);
    }

    /**
     * A fully lettered 2×2 grid: across AB, CD; down AC, BD. Solving both across words
     * auto-completes both down words.
     */
    public static Encounter square(String id) {
        String[][] layout = {{"A", "B"}, {"C", "D"}};
        return new Encounter(id, 2, 2, 1, layout,
                List.of(new ClueEntry(1, 0, 0, "AB", "First pair"), new ClueEntry(3, 1, 0, "CD", "Second pair")),
                List.of(new ClueEntry(1, 0, 0, "AC", "Left pair"), new ClueEntry(2, 0, 1, "BD", "Right pair")));
    }

    /**
     * A 6×6 ring of four 6-letter words: across ABOUND (row 0) and STRONG (row 5), down ARENAS (col 0) and
     * DOTING (col 5). They cross only at the corners. Vowels: ABOUND 3, STRONG 1, ARENAS 3, DOTING 2.
     */
    public static Encounter ring(String id) {
        String[][] layout = {
                {"A", "B", "O", "U", "N", "D"},
                {"R", "#", "#", "#", "#", "O"},
                {"E", "#", "#", "#", "#", "T"},
                {"N", "#", "#", "#", "#", "I"},
                {"A", "#", "#", "#", "#", "N"},
                {"S", "T", "R", "O", "N", "G"}};
        return new Encounter(id, 6, 6, 1, layout,
                List.of(new ClueEntry(1, 0, 0, "ABOUND", "Teem"), new ClueEntry(3, 5, 0, "STRONG", "Mighty")),
                List.of(new ClueEntry(1, 0, 0, "ARENAS", "Stadiums"), new ClueEntry(2, 0, 5, "DOTING", "Fond")));
    }

    public static PuzzleEngine engine(Encounter e, List<ActionType> types) {
        return PuzzleEngine.withTypes(e, types);
    }
}
