package com.isolscross.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClueBankTest {
    static final String JSON = """
            {
              "CAT": [
                {"clue": "Feline pet", "count": 5},
                {"clue": "See 3-Down", "count": 4},
                {"clue": "Tom, e.g.", "count": 2},
                {"clue": "Mouser", "count": 1}
              ],
              "EAT": [
                {"clue": "Dine", "count": 3}
              ]
            }
            """;

    @Test
    void picksTheBestRankedAlternate() {
        var bank = ClueBank.parse(JSON);
        assertEquals(List.of("Feline pet", "See 3-Down", "Tom, e.g.", "Mouser"), bank.clues("CAT"));
        assertEquals(Optional.of("Feline pet"), bank.alternate("CAT", "Small cat"));
    }

    @Test
    void skipsTheCurrentClueIgnoringCaseAndSpacing() {
        var bank = ClueBank.parse(JSON);
        assertEquals(Optional.of("Tom, e.g."), bank.alternate("CAT", "  feline   PET "));
        assertEquals(Optional.of("Feline pet"), bank.alternate("CAT", "Tom, e.g."));
    }

    @Test
    void skipsCrossReferences() {
        var bank = ClueBank.parse("{\"CAT\":[{\"clue\":\"See 3-Down\",\"count\":9},{\"clue\":\"*Theme\",\"count\":3}]}");
        assertEquals(Optional.empty(), bank.alternate("CAT", "Feline pet"));
    }

    @Test
    void noAlternateWhenTheOnlyClueIsCurrentOrTheAnswerIsUnknown() {
        var bank = ClueBank.parse(JSON);
        assertEquals(Optional.empty(), bank.alternate("EAT", "Dine"));
        assertEquals(Optional.empty(), bank.alternate("DOG", "Canine"));
        assertEquals(Optional.empty(), ClueBank.EMPTY.alternate("CAT", "x"));
    }

    @Test
    void missingClueFieldIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ClueBank.parse("{\"CAT\":[{\"count\":1}]}"));
    }
}
