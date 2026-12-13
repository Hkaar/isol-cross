// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * Alternate clues by answer, from the {@code clue_bank} table (spec §5.1 step 3). {@code ContentStore.clues}
 * ranks each answer's clues best-first (most used, then shortest), so that order is the reroll ranking.
 */
public final class ClueBank {
    public static final ClueBank EMPTY = new ClueBank(answer -> List.of());

    private final Function<String, List<String>> clues;

    public ClueBank(Function<String, List<String>> clues) {
        this.clues = clues;
    }

    public List<String> clues(String answer) {
        return clues.apply(answer);
    }

    /** The best-ranked clue for {@code answer} that differs from {@code currentClue} and is not a cross-reference. */
    public Optional<String> alternate(String answer, String currentClue) {
        var current = normalize(currentClue);
        for (var clue : clues(answer)) {
            if (!normalize(clue).equals(current) && !EncounterValidator.isCrossReference(clue)) return Optional.of(clue);
        }
        return Optional.empty();
    }

    private static String normalize(String clue) {
        return String.join(" ", clue.strip().split("\\s+")).toLowerCase(Locale.ROOT);
    }
}
