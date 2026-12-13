// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static com.isolscross.combat.CombatManagerTest.NO_CRITS;
import static com.isolscross.combat.CombatManagerTest.enter;
import static com.isolscross.combat.CombatManagerTest.slot;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.items.EquipSlot;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.ItemRules;
import com.isolscross.items.ItemState;
import com.isolscross.items.Loadout;
import com.isolscross.puzzle.ActionType;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.puzzle.Fixtures;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Item, relic, and Critical Tile behavior inside a fight, on 6×6 ring grids of 6-letter words. */
class CombatItemsTest {
    static final ItemRules ONE_CRIT = CombatManagerTest.withCriticalTiles(CombatManagerTest.shippedItems(), 1);

    static EncounterLibrary rings() {
        return Fixtures.library(Fixtures.ring("r1"), Fixtures.ring("r2"), Fixtures.ring("r3"));
    }

    static Foe dummy(int damage, int interval) {
        return new Foe("test", EnemyTier.STANDARD, 100, damage, interval, EnemyTraits.NONE, "test", List.of());
    }

    static CombatManager fight(long seed, Loadout loadout, ItemRules items, Foe foe, int playerHp) {
        return new CombatManager(new CombatSetup(CombatManagerTest.balance(), foe, rings(), new SeededRng(seed),
                playerHp, 0, Set.of(1), loadout, items, ClueBank.EMPTY, CombatManagerTest.NORMAL, new ManualClock()));
    }

    static Loadout equip(ItemId id) {
        return new Loadout(Map.of(id.slot(), ItemState.fresh(id)), List.of(), List.of());
    }

    static Loadout relic(ItemId id) {
        return new Loadout(Map.of(), List.of(id), List.of());
    }

    static long seedWhere(Loadout loadout, ItemRules items, Predicate<CombatManager> test) {
        for (long seed = 0; ; seed++) if (test.test(fight(seed, loadout, items, dummy(5, 3), 50))) return seed;
    }

    static Predicate<CombatManager> attack(String answer, boolean critical) {
        return cm -> slot(cm, answer).type() == ActionType.ATTACK
                && cm.puzzle().crossesCritical(slot(cm, answer)) == critical;
    }

    static CombatEvent.WordCompleted completed(List<CombatEvent> events) {
        return (CombatEvent.WordCompleted) events.stream()
                .filter(e -> e instanceof CombatEvent.WordCompleted).findFirst().orElseThrow();
    }

    @Test
    void criticalTileDoublesAfterTheFlatBonus() {
        var blade = equip(ItemId.THESAURUS_BLADE);
        var cm = fight(seedWhere(blade, ONE_CRIT, attack("ABOUND", true)), blade, ONE_CRIT, dummy(5, 3), 50);
        assertEquals(34, cm.preview(slot(cm, "ABOUND"))); // (6 × 2 + 5) × 2
        var word = completed(enter(cm, "ABOUND", "ABOUND"));
        assertEquals(34, word.amount());
        assertTrue(word.critical());
        assertEquals(66, cm.enemyHp());

        var plain = fight(seedWhere(blade, ONE_CRIT, attack("ABOUND", false)), blade, ONE_CRIT, dummy(5, 3), 50);
        var normal = completed(enter(plain, "ABOUND", "ABOUND"));
        assertEquals(17, normal.amount());
        assertFalse(normal.critical());
    }

    @Test
    void crackedCenserHealsWhenAWordCrossesACriticalTile() {
        var censer = relic(ItemId.CRACKED_CENSER);
        var cm = fight(seedWhere(censer, ONE_CRIT, attack("ABOUND", true)), censer, ONE_CRIT, dummy(5, 3), 50);
        var events = enter(cm, "ABOUND", "ABOUND");
        assertTrue(events.contains(new CombatEvent.PassiveHealed(ItemId.CRACKED_CENSER, null, 2)));
        assertEquals(52, cm.playerHp());
    }

    @Test
    void vowelStoneGrantsShieldForThreeVowelWords() {
        var stone = relic(ItemId.VOWEL_STONE);
        var cm = fight(1, stone, NO_CRITS, dummy(5, 3), 50);
        assertTrue(enter(cm, "ABOUND", "ABOUND").contains(new CombatEvent.ShieldGained(ItemId.VOWEL_STONE, null, 2)));
        assertTrue(enter(cm, "STRONG", "STRONG").stream().noneMatch(e -> e instanceof CombatEvent.ShieldGained));
        assertEquals(2, cm.shield());
    }

    @Test
    void knuckleboneSparesTheCounterOnTheFirstWrongGuessOnly() {
        var cm = fight(1, relic(ItemId.SAINTS_KNUCKLEBONE), NO_CRITS, dummy(5, 3), 50);
        assertTrue(enter(cm, "ABOUND", "XXXXXX").contains(new CombatEvent.CounterSpared()));
        assertEquals(3, cm.counter());
        assertTrue(enter(cm, "ABOUND", "XXXXXX").stream().noneMatch(e -> e instanceof CombatEvent.CounterSpared));
        assertEquals(2, cm.counter());

        var without = fight(1, Loadout.EMPTY, NO_CRITS, dummy(5, 3), 50);
        enter(without, "ABOUND", "XXXXXX");
        assertEquals(2, without.counter());
    }

    @Test
    void penitentsMantleKeepsMoreShieldAndShieldsLongRecoverWords() {
        var mantle = equip(ItemId.PENITENTS_MANTLE);
        var cm = fight(1, mantle, NO_CRITS, dummy(5, 1), 50);
        cm.addShield(10);
        enter(cm, "ABOUND", "XXXXXX");
        assertEquals(4, cm.shield()); // 10 - 5 = 5, then loses floor(1.25) = 1

        long seed = seedWhere(mantle, NO_CRITS, cm2 -> slot(cm2, "ARENAS").type() == ActionType.RECOVER);
        var recover = fight(seed, mantle, NO_CRITS, dummy(5, 3), 50);
        assertTrue(enter(recover, "ARENAS", "ARENAS")
                .contains(new CombatEvent.ShieldGained(ItemId.PENITENTS_MANTLE, null, 3)));
        assertEquals(3, recover.shield());
    }

    @Test
    void rosaryRaisesTheIntersectionCombo() {
        var rosary = equip(ItemId.ROSARY_OF_CROSSINGS);
        long seed = seedWhere(rosary, NO_CRITS, attack("ARENAS", false));
        var cm = fight(seed, rosary, NO_CRITS, dummy(5, 3), 50);
        enter(cm, "ABOUND", "ABOUND");
        assertEquals(16, completed(enter(cm, "ARENAS", "ARENAS")).amount()); // 12 × 1.35
        var plain = fight(seed, Loadout.EMPTY, NO_CRITS, dummy(5, 3), 50);
        enter(plain, "ABOUND", "ABOUND");
        assertEquals(15, completed(enter(plain, "ARENAS", "ARENAS")).amount()); // 12 × 1.25
    }

    @Test
    void inscriptionsApplyInCombat() {
        var weapon = new ItemState(ItemId.THESAURUS_BLADE, 0, List.of(Inscription.KEEN_EDGE, Inscription.LITANY));
        var loadout = new Loadout(Map.of(EquipSlot.WEAPON, weapon), List.of(), List.of());
        var cm = fight(seedWhere(loadout, NO_CRITS, attack("ABOUND", false)), loadout, NO_CRITS, dummy(5, 3), 50);
        var events = enter(cm, "ABOUND", "ABOUND");
        assertEquals(18, completed(events).amount()); // 6 × 2 + 5 + 1
        assertTrue(events.contains(new CombatEvent.PassiveHealed(ItemId.THESAURUS_BLADE,
                Inscription.LITANY, 1)));
        assertEquals(51, cm.playerHp());
    }

    @Test
    void criticalPlacementIsSeeded() {
        assertEquals(criticals(fight(42, Loadout.EMPTY, ONE_CRIT, dummy(5, 3), 50)),
                criticals(fight(42, Loadout.EMPTY, ONE_CRIT, dummy(5, 3), 50)));
        var seen = new HashSet<List<String>>();
        for (long seed = 0; seed < 20; seed++) {
            var cells = criticals(fight(seed, Loadout.EMPTY, ONE_CRIT, dummy(5, 3), 50));
            assertEquals(1, cells.size());
            seen.add(cells);
        }
        assertTrue(seen.size() > 1);
        assertEquals(List.of(), criticals(fight(42, Loadout.EMPTY, NO_CRITS, dummy(5, 3), 50)));
    }

    @Test
    void sameSeedReplaysAFightWithItems() {
        var loadout = new Loadout(Map.of(EquipSlot.WEAPON, ItemState.fresh(ItemId.THESAURUS_BLADE)),
                List.of(ItemId.VOWEL_STONE, ItemId.CRACKED_CENSER), List.of());
        assertEquals(transcript(7, loadout), transcript(7, loadout));
        assertNotEquals(transcript(7, loadout), transcript(8, loadout));
    }

    @Test
    void regularEnemiesHaveOnePhase() {
        var cm = fight(1, Loadout.EMPTY, NO_CRITS, dummy(5, 3), 50);
        assertEquals(1, cm.phase());
        assertEquals(1, cm.phaseCount());
        assertEquals(100, cm.enemyMaxHp());
        assertEquals(5, cm.enemyDamage());
    }

    private static List<String> criticals(CombatManager cm) {
        var out = new ArrayList<String>();
        var p = cm.puzzle();
        for (int r = 0; r < p.rows(); r++) for (int c = 0; c < p.cols(); c++) if (p.isCritical(r, c)) out.add(r + "," + c);
        return out;
    }

    private static List<String> transcript(long seed, Loadout loadout) {
        var cm = fight(seed, loadout, ONE_CRIT, dummy(5, 2), 60);
        var out = new ArrayList<String>();
        out.add(criticals(cm) + "" + cm.puzzle().slots());
        out.add(enter(cm, "ABOUND", "ABOUND").toString());
        out.add(enter(cm, "ARENAS", "XXXXXX").toString());
        out.add(enter(cm, "STRONG", "STRONG").toString() + cm.enemyHp() + "/" + cm.playerHp() + "/" + cm.shield());
        return out;
    }
}
