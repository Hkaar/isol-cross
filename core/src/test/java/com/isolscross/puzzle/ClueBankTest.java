// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClueBankTest {
    static final ClueBank BANK = Fixtures.bank(Map.of(
            "CAT", List.of("Feline pet", "See 3-Down", "Tom, e.g.", "Mouser"),
            "EAT", List.of("Dine")));

    @Test
    void picksTheBestRankedAlternate() {
        var bank = BANK;
        assertEquals(List.of("Feline pet", "See 3-Down", "Tom, e.g.", "Mouser"), bank.clues("CAT"));
        assertEquals(Optional.of("Feline pet"), bank.alternate("CAT", "Small cat"));
    }

    @Test
    void skipsTheCurrentClueIgnoringCaseAndSpacing() {
        var bank = BANK;
        assertEquals(Optional.of("Tom, e.g."), bank.alternate("CAT", "  feline   PET "));
        assertEquals(Optional.of("Feline pet"), bank.alternate("CAT", "Tom, e.g."));
    }

    @Test
    void skipsCrossReferences() {
        var bank = Fixtures.bank(Map.of("CAT", List.of("See 3-Down", "*Theme")));
        assertEquals(Optional.empty(), bank.alternate("CAT", "Feline pet"));
    }

    @Test
    void noAlternateWhenTheOnlyClueIsCurrentOrTheAnswerIsUnknown() {
        var bank = BANK;
        assertEquals(Optional.empty(), bank.alternate("EAT", "Dine"));
        assertEquals(Optional.empty(), bank.alternate("DOG", "Canine"));
        assertEquals(Optional.empty(), ClueBank.EMPTY.alternate("CAT", "x"));
    }
}
