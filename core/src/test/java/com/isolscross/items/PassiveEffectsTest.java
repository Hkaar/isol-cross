// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

import static com.isolscross.puzzle.ActionType.ATTACK;
import static com.isolscross.puzzle.ActionType.MANA;
import static com.isolscross.puzzle.ActionType.RECOVER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.puzzle.ActionType;
import com.isolscross.puzzle.Direction;
import com.isolscross.puzzle.Slot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PassiveEffectsTest {
    static final ItemRules RULES = ItemRulesTest.shipped();

    record Grant(String kind, ItemId item, Inscription inscription, int amount) {}

    static final class Recorder implements PassiveTarget {
        final List<Grant> grants = new ArrayList<>();

        @Override
        public void gainShield(ItemId item, Inscription inscription, int amount) {
            grants.add(new Grant("shield", item, inscription, amount));
        }

        @Override
        public void heal(ItemId item, Inscription inscription, int amount) {
            grants.add(new Grant("heal", item, inscription, amount));
        }
    }

    static Slot word(String answer, ActionType type) {
        return new Slot(0, Direction.ACROSS, 1, 0, 0, answer, "clue", type);
    }

    static PassiveEffects equipped(ItemId id, int strengthens, Inscription... inscriptions) {
        var item = new ItemState(id, strengthens, List.of(inscriptions));
        return PassiveEffects.from(new Loadout(Map.of(id.slot(), item), List.of(), List.of()), RULES);
    }

    static PassiveEffects relics(ItemId... ids) {
        return PassiveEffects.from(new Loadout(Map.of(), List.of(ids), List.of()), RULES);
    }

    static List<Grant> complete(PassiveEffects effects, Slot slot, boolean critical) {
        var r = new Recorder();
        effects.onWordComplete(new CompletedWord(slot, 10, critical, false), r);
        return r.grants;
    }

    @Test
    void emptyLoadoutChangesNothing() {
        var none = PassiveEffects.from(Loadout.EMPTY, RULES);
        assertEquals(0, none.flatBonus(word("ABOUND", ATTACK)));
        assertEquals(0.25, none.intersectionBonus(0.25));
        assertEquals(0.5, none.shieldDecay(0.5));
        assertTrue(none.wrongGuessAdvancesCounter(0));
        assertEquals(List.of(), complete(none, word("ABOUND", RECOVER), true));
    }

    @Test
    void thesaurusBladeAddsPrimaryToLongAttackWords() {
        var blade = equipped(ItemId.THESAURUS_BLADE, 0);
        assertEquals(5, blade.flatBonus(word("ABOUND", ATTACK)));
        assertEquals(0, blade.flatBonus(word("ABOUN", ATTACK)));
        assertEquals(0, blade.flatBonus(word("ABOUND", RECOVER)));
        assertEquals(8, equipped(ItemId.THESAURUS_BLADE, 1).flatBonus(word("ABOUND", ATTACK)));
        assertEquals(12, equipped(ItemId.THESAURUS_BLADE, 2).flatBonus(word("ABOUND", ATTACK)));
    }

    @Test
    void penitentsMantleSlowsDecayAndShieldsLongRecoverWords() {
        var mantle = equipped(ItemId.PENITENTS_MANTLE, 0);
        assertEquals(0.25, mantle.shieldDecay(0.5));
        assertEquals(List.of(new Grant("shield", ItemId.PENITENTS_MANTLE, null, 3)),
                complete(mantle, word("ARENA", RECOVER), false));
        assertEquals(List.of(), complete(mantle, word("AREA", RECOVER), false));
        assertEquals(List.of(), complete(mantle, word("ARENA", ATTACK), false));
        assertEquals(List.of(new Grant("shield", ItemId.PENITENTS_MANTLE, null, 5)),
                complete(equipped(ItemId.PENITENTS_MANTLE, 1), word("ARENA", RECOVER), false));
    }

    @Test
    void rosaryRaisesComboRateAndAddsManaToManaWords() {
        var rosary = equipped(ItemId.ROSARY_OF_CROSSINGS, 0);
        assertEquals(0.35, rosary.intersectionBonus(0.25), 1e-9);
        assertEquals(1, rosary.flatBonus(word("ABC", MANA)));
        assertEquals(0, rosary.flatBonus(word("ABC", ATTACK)));
        assertEquals(2, equipped(ItemId.ROSARY_OF_CROSSINGS, 1).flatBonus(word("ABC", MANA)));
    }

    @Test
    void vowelStoneShieldsWordsWithThreeVowels() {
        var stone = relics(ItemId.VOWEL_STONE);
        assertEquals(List.of(new Grant("shield", ItemId.VOWEL_STONE, null, 2)),
                complete(stone, word("ABOUND", ATTACK), false));
        assertEquals(List.of(), complete(stone, word("DOTING", ATTACK), false));
    }

    @Test
    void knuckleboneSparesOnlyTheFirstWrongGuess() {
        var bone = relics(ItemId.SAINTS_KNUCKLEBONE);
        assertFalse(bone.wrongGuessAdvancesCounter(0));
        assertTrue(bone.wrongGuessAdvancesCounter(1));
    }

    @Test
    void crackedCenserHealsOnCriticalWords() {
        var censer = relics(ItemId.CRACKED_CENSER);
        assertEquals(List.of(new Grant("heal", ItemId.CRACKED_CENSER, null, 2)),
                complete(censer, word("AB", ATTACK), true));
        assertEquals(List.of(), complete(censer, word("AB", ATTACK), false));
    }

    @Test
    void keenEdgeAndDevotionAddFlatBonusesByType() {
        var keen = equipped(ItemId.THESAURUS_BLADE, 0, Inscription.KEEN_EDGE);
        assertEquals(1, keen.flatBonus(word("AB", ATTACK)));
        assertEquals(6, keen.flatBonus(word("ABOUND", ATTACK)));
        var devotion = equipped(ItemId.PENITENTS_MANTLE, 0, Inscription.DEVOTION);
        assertEquals(1, devotion.flatBonus(word("AB", MANA)));
        assertEquals(0, devotion.flatBonus(word("AB", RECOVER)));
    }

    @Test
    void wardingShieldsRecoverWordsAndNamesItsItem() {
        var warding = equipped(ItemId.ROSARY_OF_CROSSINGS, 0, Inscription.WARDING);
        assertEquals(List.of(new Grant("shield", ItemId.ROSARY_OF_CROSSINGS, Inscription.WARDING, 1)),
                complete(warding, word("AB", RECOVER), false));
        assertEquals(List.of(), complete(warding, word("AB", ATTACK), false));
    }

    @Test
    void bindingAddsToTheComboRateAfterAnyOverride() {
        assertEquals(0.30, equipped(ItemId.THESAURUS_BLADE, 0, Inscription.BINDING).intersectionBonus(0.25), 1e-9);
        assertEquals(0.40, equipped(ItemId.ROSARY_OF_CROSSINGS, 0, Inscription.BINDING).intersectionBonus(0.25), 1e-9);
        var twice = equipped(ItemId.ROSARY_OF_CROSSINGS, 0, Inscription.BINDING, Inscription.BINDING);
        assertEquals(0.45, twice.intersectionBonus(0.25), 1e-9);
    }

    @Test
    void litanyHealsOnSixLetterWords() {
        var litany = equipped(ItemId.THESAURUS_BLADE, 0, Inscription.LITANY);
        assertEquals(List.of(new Grant("heal", ItemId.THESAURUS_BLADE, Inscription.LITANY, 1)),
                complete(litany, word("DOTING", MANA), false));
        assertEquals(List.of(), complete(litany, word("DOTE", MANA), false));
    }

    @Test
    void effectsStackAcrossTheLoadoutInSlotThenRelicOrder() {
        var loadout = new Loadout(Map.of(
                EquipSlot.ARMOR, new ItemState(ItemId.PENITENTS_MANTLE, 0, List.of(Inscription.WARDING)),
                EquipSlot.WEAPON, new ItemState(ItemId.THESAURUS_BLADE, 1, List.of(Inscription.KEEN_EDGE))),
                List.of(ItemId.VOWEL_STONE), List.of());
        var effects = PassiveEffects.from(loadout, RULES);
        assertEquals(9, effects.flatBonus(word("ABOUND", ATTACK)));
        assertEquals(List.of(
                new Grant("shield", ItemId.PENITENTS_MANTLE, null, 3),
                new Grant("shield", ItemId.PENITENTS_MANTLE, Inscription.WARDING, 1),
                new Grant("shield", ItemId.VOWEL_STONE, null, 2)), complete(effects, word("ARENAS", RECOVER), false));
    }
}
