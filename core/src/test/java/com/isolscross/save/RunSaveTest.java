// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.PotionType;
import com.isolscross.error.SaveCorruptedException;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.map.NodeType;
import com.isolscross.puzzle.Encounter;
import com.isolscross.puzzle.Fixtures;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.run.GridTier;
import com.isolscross.run.Reward;
import com.isolscross.run.RunRules;
import com.isolscross.run.RunState;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RunSaveTest {
    static RunRules rules;
    static List<Encounter> grids;

    @BeforeAll
    static void load() throws Exception {
        rules = RunRules.parse(Files.readString(Path.of("..", "assets", "data", "run.json")));
        grids = new ArrayList<>();
        for (int i = 0; i < 12; i++) grids.add(Fixtures.square("g" + i));
    }

    static final class MemoryStore implements SaveStore {
        String json;

        @Override
        public String load() {
            return json;
        }

        @Override
        public void save(String json) {
            this.json = json;
        }

        @Override
        public void delete() {
            json = null;
        }
    }

    /** A run one node in, with inventory, re-forges, score, potions, and a used grid. */
    static RunState played(long seed) {
        var r = new RunState(seed, rules, 60, DifficultyLevel.NORMAL);
        r.chooseStartingSkill(SkillId.CLUE_REROLL);
        var library = Fixtures.library(grids, r);
        r.enter(r.choices().get(0));
        library.next(r.rng(), r.difficultyTiers(), GridTier.STANDARD);
        r.recordWordSolved(5);
        r.recordDefeat(EnemyTier.STANDARD);
        r.applyReward(new Reward(200, List.of(PotionType.HEALING), ItemId.THESAURUS_BLADE, null));
        r.completeNode();
        r.grant(ItemId.VOWEL_STONE);
        r.grant(ItemId.PENITENTS_MANTLE);
        r.unequip(EquipSlot.ARMOR);
        r.strengthen(EquipSlot.WEAPON);
        r.inscribe(EquipSlot.WEAPON);
        r.setHp(41);
        for (int i = 0; i < 4; i++) r.openChest();
        return r;
    }

    static void walkUntilChoice(RunState r, NodeType type) {
        while (r.choices().stream().noneMatch(n -> n.type() == type)) {
            r.enter(r.choices().get(0));
            r.completeNode();
        }
        r.enter(r.choices().stream().filter(n -> n.type() == type).findFirst().orElseThrow());
    }

    static void assertSameFuture(RunState a, RunState b) {
        assertEquals(a.rollShopStock(), b.rollShopStock());
        assertEquals(a.rollCombatReward(NodeType.ELITE, false), b.rollCombatReward(NodeType.ELITE, false));
        assertEquals(a.openChest(), b.openChest());
        for (int i = 0; i < 20; i++) assertEquals(a.rng().nextLong(), b.rng().nextLong());
        assertEquals(a.snapshot(), b.snapshot());
    }

    @Test
    void roundTripRestoresTheWholeRun() {
        for (long seed = 0; seed < 30; seed++) {
            var r = played(seed);
            var json = RunSave.toJson(r);
            var back = RunSave.fromJson(json, rules);
            assertEquals(r.snapshot(), back.snapshot(), "seed " + seed);
            assertEquals(json, RunSave.toJson(back));
            assertEquals(r.map(), back.map());
            assertEquals(r.choices(), back.choices());
            assertEquals(r.loadout(), back.loadout());
            assertEquals(r.equipment(), back.equipment());
            assertEquals(r.score(), back.score());
            assertEquals(r.usedEncounters(), back.usedEncounters());
            assertEquals(1, back.usedEncounters().size());
            assertEquals(r.hp(), back.hp());
            assertFalse(back.inNode());
            assertSameFuture(r, back);
        }
    }

    @Test
    void floorStartSaveRoundTrips() {
        var r = played(8);
        while (r.current().type() != NodeType.BOSS) {
            r.enter(r.choices().get(0));
            r.completeNode();
        }
        r.recordDefeat(EnemyTier.BOSS);
        r.advanceFloor();
        var back = RunSave.fromJson(RunSave.toJson(r), rules);
        assertEquals(2, back.floor());
        assertNull(back.current());
        assertTrue(back.visited().isEmpty());
        assertEquals(r.map(), back.map());
        assertSameFuture(r, back);
    }

    @Test
    void resumingInsideAShopReproducesTheStock() throws Exception {
        var r = played(21);
        walkUntilChoice(r, NodeType.SHOP);
        var store = new MemoryStore();
        RunSave.save(r, store);
        int goldAtEntry = r.gold();
        var stock = r.rollShopStock();
        assertTrue(stock.stream().anyMatch(r::buy));
        assertNotEquals(goldAtEntry, r.gold());
        RunSave.save(r, store);

        var resumed = RunSave.load(store, rules, 1);
        assertTrue(resumed.inNode());
        assertEquals(r.current(), resumed.current());
        assertEquals(goldAtEntry, resumed.gold());
        assertEquals(stock, resumed.rollShopStock());
        assertThrows(IllegalStateException.class, () -> resumed.enter(resumed.choices().get(0)));
    }

    @Test
    void resumingInsideAChestReproducesTheOutcome() {
        int checked = 0;
        for (long seed = 0; seed < 40; seed++) {
            var r = new RunState(seed, rules, 60, DifficultyLevel.NORMAL);
            if (r.map().nodes().stream().noneMatch(n -> n.type() == NodeType.CHEST)) continue;
            try {
                walkUntilChoice(r, NodeType.CHEST);
            } catch (IndexOutOfBoundsException | IllegalArgumentException missed) {
                continue;
            }
            var json = RunSave.toJson(r);
            var outcome = r.openChest();
            var resumed = RunSave.fromJson(json, rules);
            assertEquals(outcome, resumed.openChest(), "seed " + seed);
            assertEquals(r.snapshot(), resumed.snapshot());
            checked++;
        }
        assertTrue(checked >= 5, "chest seeds checked: " + checked);
    }

    @Test
    void resumingInsideACombatDrawsTheSameGrid() {
        var r = played(5);
        walkUntilChoice(r, NodeType.COMBAT);
        var json = RunSave.toJson(r);
        var grid = Fixtures.library(grids, r).next(r.rng(), r.difficultyTiers(), GridTier.STANDARD);
        var resumed = RunSave.fromJson(json, rules);
        assertFalse(resumed.usedEncounters().contains(grid.puzzleId()));
        var again = Fixtures.library(grids, resumed).next(resumed.rng(), resumed.difficultyTiers(),
                GridTier.STANDARD);
        assertEquals(grid.puzzleId(), again.puzzleId());
        assertEquals(r.snapshot(), resumed.snapshot());
    }

    @Test
    void nodeEntrySnapshotIsTakenOnEnter() {
        var r = played(3);
        assertThrows(IllegalStateException.class, r::snapshotAtNodeEntry);
        r.enter(r.choices().get(0));
        var entry = r.snapshotAtNodeEntry();
        assertEquals(r.snapshot(), entry);
        r.rng().nextLong();
        assertEquals(entry, r.resumePoint());
        assertNotEquals(entry, r.snapshot());
        r.completeNode();
        assertEquals(r.snapshot(), r.resumePoint());
    }

    @Test
    void sameSeedAndActionsGiveTheSameSave() {
        assertEquals(RunSave.toJson(played(99)), RunSave.toJson(played(99)));
        assertNotEquals(RunSave.toJson(played(99)), RunSave.toJson(played(98)));
    }

    @Test
    void damagedSaveThrowsSaveCorruptedExceptionWithSlot() {
        var store = new MemoryStore();
        store.save("{\"version\":1}");
        var e = assertThrows(SaveCorruptedException.class, () -> RunSave.load(store, rules, 2));
        assertEquals(2, e.getSlot());
        assertInstanceOf(IllegalArgumentException.class, e.getCause());
    }

    @Test
    void storeSlotCanBeEmptiedAndBadSavesAreRejected() throws Exception {
        var store = new MemoryStore();
        assertNull(RunSave.load(store, rules, 1));
        RunSave.save(played(1), store);
        assertEquals(played(1).hp(), RunSave.load(store, rules, 1).hp());
        store.delete();
        assertNull(RunSave.load(store, rules, 1));
        assertThrows(IllegalArgumentException.class, () -> RunSave.fromJson("{\"version\":99}", rules));
        assertThrows(IllegalArgumentException.class, () -> RunSave.fromJson("{\"version\":1}", rules));
    }

    @Test
    void difficultySurvivesTheRoundTrip() {
        var r = new RunState(4, rules, 60, DifficultyLevel.HARD);
        var back = RunSave.fromJson(RunSave.toJson(r), rules);
        assertEquals(DifficultyLevel.HARD, back.difficulty().level());
        assertEquals(r.difficultyTiers(), back.difficultyTiers());
    }

    @Test
    void savesFromBeforeDifficultyLevelsAreRejected() {
        var json = RunSave.toJson(played(2));
        var v1 = json.replace("\"version\":" + RunSave.VERSION, "\"version\":1").replace("\"difficulty\":\"NORMAL\",", "");
        assertNotEquals(json, v1);
        assertThrows(IllegalArgumentException.class, () -> RunSave.fromJson(v1, rules));
    }
}
