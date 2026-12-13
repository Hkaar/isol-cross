// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.RunState;
import java.util.List;
import java.util.Map;

public final class Fixtures {
    private Fixtures() {}

    /** The spec §5.2 example (CAT/RUN/EAT across, CAR/TREE/NOT down). */
    public static Encounter spec() {
        String[][] layout = {
                {"C", "A", "T", "#", "#"},
                {"A", "#", "R", "U", "N"},
                {"R", "#", "E", "#", "O"},
                {"#", "#", "E", "A", "T"},
                {"#", "#", "#", "#", "#"}};
        return new Encounter("nyt_1998_04_12_sub01", 5, 5, 1, layout,
                List.of(new ClueEntry(1, 0, 0, "CAT", "Feline pet"), new ClueEntry(3, 1, 2, "RUN", "Sprint"),
                        new ClueEntry(5, 3, 2, "EAT", "Have dinner")),
                List.of(new ClueEntry(1, 0, 0, "CAR", "Automobile"), new ClueEntry(2, 0, 2, "TREE", "Oak or pine"),
                        new ClueEntry(4, 1, 4, "NOT", "In no way")));
    }

    /** A library over an in-memory content.db holding {@code grids}. */
    public static EncounterLibrary library(Encounter... grids) {
        return new EncounterLibrary(ContentDb.store(grids));
    }

    /** As {@link #library(Encounter...)}, recording used ids in {@code run}. */
    public static EncounterLibrary library(List<Encounter> grids, RunState run) {
        return new EncounterLibrary(ContentDb.store(grids.toArray(Encounter[]::new)), run);
    }

    /** A clue bank answering from {@code clues}, best clue first. */
    public static ClueBank bank(Map<String, List<String>> clues) {
        return new ClueBank(a -> clues.getOrDefault(a, List.of()));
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
