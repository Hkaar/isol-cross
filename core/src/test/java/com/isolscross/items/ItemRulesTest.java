// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemRulesTest {
    static ItemRules shipped() {
        try {
            return ItemRules.parse(Files.readString(Path.of("..", "assets", "data", "items.json")));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void shippedValuesMatchSpec() {
        var r = shipped();
        assertEquals(5, r.primaries().get(ItemId.THESAURUS_BLADE));
        assertEquals(3, r.primaries().get(ItemId.PENITENTS_MANTLE));
        assertEquals(1, r.primaries().get(ItemId.ROSARY_OF_CROSSINGS));
        assertEquals(6, r.bladeMinLength());
        assertEquals(5, r.mantleMinLength());
        assertEquals(0.25, r.mantleShieldDecay());
        assertEquals(0.35, r.rosaryIntersectionBonus());
        assertEquals(2, r.vowelStoneShield());
        assertEquals(3, r.vowelStoneMinVowels());
        assertEquals(2, r.censerHeal());
        assertEquals(1, r.inscriptionAmount(Inscription.KEEN_EDGE));
        assertEquals(0.05, r.inscriptions().get(Inscription.BINDING));
        assertEquals(6, r.litanyMinLength());
        assertEquals(1, r.skillCost(SkillId.REVEAL_LETTER));
        assertEquals(1, r.skillCost(SkillId.CLUE_REROLL));
        assertEquals(3, r.skillCost(SkillId.CROSS_SLASH));
        assertEquals(6, r.crossSlashSplash());
        assertEquals(1, r.criticalTilesPerGrid());
    }

    @Test
    void strengthenMultipliesByHalfAgainRoundedUp() {
        var r = shipped();
        assertEquals(5, r.strengthened(5, 0));
        assertEquals(8, r.strengthened(5, 1));
        assertEquals(12, r.strengthened(5, 2));
        assertEquals(5, r.strengthened(3, 1));
        assertEquals(8, r.strengthened(3, 2));
        assertEquals(2, r.strengthened(1, 1));
        assertEquals(3, r.strengthened(1, 2));
        assertEquals(8, r.primary(new ItemState(ItemId.THESAURUS_BLADE, 1, List.of())));
        assertEquals(0, r.primary(ItemState.fresh(ItemId.VOWEL_STONE)));
    }

    @Test
    void missingFieldIsRejected() {
        var e = assertThrows(IllegalArgumentException.class, () -> ItemRules.parse("{\"equipment\":{}}"));
        assertEquals("Data JSON missing field: THESAURUS_BLADE", e.getMessage());
    }
}
