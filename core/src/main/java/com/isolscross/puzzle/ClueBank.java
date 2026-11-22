package com.isolscross.puzzle;

import com.badlogic.gdx.utils.JsonReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Alternate clues by answer, from assets/data/clue_bank.json (spec §5.1 step 3). The pipeline writes each
 * answer's clues best-first (most used, then shortest), so that order is the reroll ranking.
 */
public final class ClueBank {
    public static final ClueBank EMPTY = new ClueBank(Map.of());

    private final Map<String, List<String>> clues;

    public ClueBank(Map<String, List<String>> clues) {
        var copy = new HashMap<String, List<String>>();
        clues.forEach((answer, list) -> copy.put(answer, List.copyOf(list)));
        this.clues = Map.copyOf(copy);
    }

    public static ClueBank parse(String json) {
        var root = new JsonReader().parse(json);
        var out = new HashMap<String, List<String>>();
        for (var answer = root.child; answer != null; answer = answer.next) {
            var list = new ArrayList<String>();
            for (var entry = answer.child; entry != null; entry = entry.next) {
                var clue = entry.get("clue");
                if (clue == null) throw new IllegalArgumentException("Data JSON missing field: clue");
                list.add(clue.asString());
            }
            out.put(answer.name, list);
        }
        return new ClueBank(out);
    }

    public List<String> clues(String answer) {
        return clues.getOrDefault(answer, List.of());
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
