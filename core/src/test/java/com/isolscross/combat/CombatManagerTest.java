// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.CombatManager.Outcome;
import com.isolscross.items.ItemRules;
import com.isolscross.items.Loadout;
import com.isolscross.puzzle.ActionType;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.puzzle.Fixtures;
import com.isolscross.puzzle.PuzzleEngine.ActionShares;
import com.isolscross.puzzle.Slot;
import com.isolscross.run.Difficulty;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.RunRules;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CombatManagerTest {
    static Balance balance() {
        return new Balance(60, 2, 1, 0.5, 1, 10, 1, 0.5, 0.5, 2, 0.25,
                new ActionShares(0.25, 0.25), 3, 3, 15, 3, 2, 1.25, 10);
    }

    static ItemRules shippedItems() {
        try {
            return ItemRules.parse(GameDataTest.asset("items.json"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static ItemRules withCriticalTiles(ItemRules r, int tiles) {
        return new ItemRules(r.primaries(), r.bladeMinLength(), r.mantleMinLength(), r.mantleShieldDecay(),
                r.rosaryIntersectionBonus(), r.strengthenMultiplier(), r.vowelStoneShield(), r.vowelStoneMinVowels(),
                r.censerHeal(), r.inscriptions(), r.litanyMinLength(), r.skillCosts(), r.crossSlashSplash(), tiles);
    }

    /** Shipped item numbers without Critical Tiles, so outputs in the older tests stay unmodified. */
    static final ItemRules NO_CRITS = withCriticalTiles(shippedItems(), 0);

    static EncounterLibrary squares() {
        return Fixtures.library(Fixtures.square("a"), Fixtures.square("b"), Fixtures.square("c"));
    }

    static Difficulty difficulty(DifficultyLevel level) {
        try {
            return RunRules.parse(GameDataTest.asset("run.json")).difficulty(level);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static final Difficulty NORMAL = difficulty(DifficultyLevel.NORMAL);

    static CombatSetup setup(long seed, Foe foe, EncounterLibrary library, int playerHp, int cursedBurns) {
        return new CombatSetup(balance(), foe, library, new SeededRng(seed), playerHp, cursedBurns, Set.of(1),
                Loadout.EMPTY, NO_CRITS, ClueBank.EMPTY, NORMAL, new ManualClock());
    }

    static final BrainFreezeRule HEAL_4 = new BrainFreezeRule(BrainFreezeRule.Effect.ENEMY_HEAL, 1.0, 4, 0);
    static final EnemyTraits HEALER = new EnemyTraits(List.of(HEAL_4), 0, 0, 0);

    static CombatManager combat(long seed, int enemyHp, int damage, int interval, int playerHp) {
        return combat(seed, enemyHp, damage, interval, playerHp, HEALER);
    }

    static CombatManager combat(long seed, int enemyHp, int damage, int interval, int playerHp,
                                EnemyTraits traits) {
        var foe = new Foe("test", EnemyTier.STANDARD, enemyHp, damage, interval, traits, "test", List.of());
        return new CombatManager(setup(seed, foe, squares(), playerHp, 0));
    }

    static Slot slot(CombatManager cm, String answer) {
        return cm.puzzle().slots().stream().filter(s -> s.answer().equals(answer)).findFirst().orElseThrow();
    }

    static List<CombatEvent> enter(CombatManager cm, String answer, String letters) {
        var p = cm.puzzle();
        p.selectSlot(slot(cm, answer));
        for (char ch : letters.toCharArray()) p.type(ch);
        return cm.submit();
    }

    /** Seed whose first grid gives AB the requested type. */
    static long seedWhereAbIs(ActionType type) {
        return seedWhereAbIs(type, HEALER);
    }

    static long seedWhereAbIs(ActionType type, EnemyTraits traits) {
        for (long seed = 0; ; seed++) {
            if (slot(combat(seed, 50, 5, 3, 60, traits), "AB").type() == type) return seed;
        }
    }

    @Test
    void wrongGuessCostsAMoveAndRollsBrainFreeze() {
        var cm = combat(seedWhereAbIs(ActionType.ATTACK), 50, 5, 3, 60);
        enter(cm, "AB", "AB"); // 4 damage
        assertEquals(46, cm.enemyHp());
        var events = enter(cm, "CD", "XY");
        assertInstanceOf(CombatEvent.WordWrong.class, events.get(0));
        assertEquals(new CombatEvent.BrainFreeze(BrainFreezeRule.Effect.ENEMY_HEAL, 4), events.get(1));
        assertEquals(50, cm.enemyHp());
        assertEquals(1, cm.counter());
    }

    @Test
    void brainFreezeHealIsCappedAtMaxHp() {
        var cm = combat(1, 50, 5, 3, 60);
        enter(cm, "AB", "XY");
        assertEquals(50, cm.enemyHp());
    }

    @Test
    void enemyAttacksWhenCounterHitsZeroAndCounterResets() {
        var cm = combat(1, 50, 5, 3, 60);
        enter(cm, "AB", "XY");
        enter(cm, "AB", "XY");
        assertEquals(1, cm.counter());
        var events = enter(cm, "AB", "XY");
        assertEquals(new CombatEvent.EnemyAttack(5, 0, 1), events.get(events.size() - 1));
        assertEquals(55, cm.playerHp());
        assertEquals(2, cm.mana()); // starting 1 + 1 for the hit
        assertEquals(3, cm.counter());
    }

    @Test
    void autoCompletionIsNotAMoveAndExhaustedGridReloadsWithStateCarriedOver() {
        var cm = combat(7, 500, 5, 3, 40);
        String firstId = cm.puzzle().encounter().puzzleId();
        enter(cm, "AB", "AB");
        var events = enter(cm, "CD", "CD");
        long autos = events.stream()
                .filter(e -> e instanceof CombatEvent.WordCompleted w && w.autoCompleted()).count();
        assertEquals(2, autos);
        assertEquals(1, cm.counter()); // two moves, not four
        var last = events.get(events.size() - 1);
        assertInstanceOf(CombatEvent.GridExhausted.class, last);
        assertNotEquals(firstId, cm.puzzle().encounter().puzzleId());
        assertTrue(cm.puzzle().slots().stream().noneMatch(cm.puzzle()::isSolved));
        assertEquals(1, cm.counter());
    }

    @Test
    void killingTheEnemyEndsCombatBeforeItCanAct() {
        var cm = combat(seedWhereAbIs(ActionType.ATTACK), 4, 50, 1, 60);
        var events = enter(cm, "AB", "AB");
        assertEquals(Outcome.VICTORY, cm.outcome());
        assertInstanceOf(CombatEvent.Victory.class, events.get(events.size() - 1));
        assertEquals(60, cm.playerHp());
        assertEquals(List.of(), enter(cm, "CD", "CD"));
    }

    @Test
    void healingAtFullHpReportsNothingApplied() {
        var cm = combat(seedWhereAbIs(ActionType.RECOVER), 50, 5, 3, 60);
        var word = (CombatEvent.WordCompleted) enter(cm, "AB", "AB").get(0);
        assertTrue(word.amount() > 0);
        assertEquals(0, word.applied());
    }

    @Test
    void reachingZeroHpIsDefeat() {
        var cm = combat(1, 50, 5, 1, 5);
        var events = enter(cm, "AB", "XY");
        assertEquals(Outcome.DEFEAT, cm.outcome());
        assertInstanceOf(CombatEvent.Defeat.class, events.get(events.size() - 1));
    }

    @Test
    void shieldAbsorbsThenDecaysByHalfRoundedDown() {
        var cm = combat(1, 50, 5, 1, 60);
        cm.addShield(10);
        enter(cm, "AB", "XY");
        assertEquals(60, cm.playerHp());
        assertEquals(3, cm.shield()); // 10 - 5 = 5, then loses floor(2.5) = 2
    }

    @Test
    void sameSeedReplaysTheSameFight() {
        assertEquals(transcript(99), transcript(99));
        assertNotEquals(transcript(99).get(0), transcript(100).get(0));
    }

    static final EnemyTraits ALL_BURNING = new EnemyTraits(List.of(), 4, 0, 0);

    @Test
    void burnTilesHurtWhenANonRecoverWordIsSubmittedThroughThem() {
        var cm = combat(seedWhereAbIs(ActionType.ATTACK, ALL_BURNING), 50, 5, 3, 60, ALL_BURNING);
        var events = enter(cm, "AB", "AB");
        assertEquals(new CombatEvent.BurnTriggered(2, 6), events.get(0));
        assertEquals(54, cm.playerHp());
        assertEquals(2, cm.puzzle().burnCount());
    }

    @Test
    void correctRecoverWordNeutralizesBurns() {
        var cm = combat(seedWhereAbIs(ActionType.RECOVER, ALL_BURNING), 50, 5, 3, 60, ALL_BURNING);
        var events = enter(cm, "AB", "AB");
        assertEquals(new CombatEvent.BurnNeutralized(2), events.get(0));
        assertEquals(60, cm.playerHp());
        assertEquals(2, cm.puzzle().burnCount());
    }

    @Test
    void wrongGuessThroughBurnsHurtsAndKeepsThem() {
        var cm = combat(1, 50, 5, 3, 60, ALL_BURNING);
        assertEquals(new CombatEvent.BurnTriggered(2, 6), enter(cm, "AB", "XY").get(0));
        assertEquals(4, cm.puzzle().burnCount());
        enter(cm, "AB", "XY");
        assertEquals(48, cm.playerHp());
    }

    @Test
    void burnBrainFreezeRespectsItsGridLimit() {
        var rule = new BrainFreezeRule(BrainFreezeRule.Effect.PLACE_BURN, 1.0, 1, 1);
        var cm = combat(1, 50, 5, 9, 60, new EnemyTraits(List.of(rule), 0, 0, 0));
        enter(cm, "AB", "XY");
        enter(cm, "AB", "XY");
        assertEquals(1, cm.puzzle().burnCount());
    }

    @Test
    void lockedCellsCannotBeTypedAndOpenAfterTheirMoves() {
        var cm = combat(1, 50, 5, 9, 60, new EnemyTraits(List.of(), 0, 1, 0));
        var p = cm.puzzle();
        int lr = -1;
        int lc = -1;
        for (int r = 0; r < 2; r++) for (int c = 0; c < 2; c++) if (p.lockMoves(r, c) > 0) { lr = r; lc = c; }
        assertEquals(3, p.lockMoves(lr, lc));
        p.selectSlot(slot(cm, lr == 0 ? "AB" : "CD"));
        p.type('Q');
        p.type('Q');
        assertEquals(0, p.entry(lr, lc));
        assertTrue(!p.canSubmit());
        cm.drink(PotionType.MANA);
        assertEquals(2, p.lockMoves(lr, lc));
        cm.drink(PotionType.MANA);
        cm.drink(PotionType.MANA);
        assertEquals(0, p.lockMoves(lr, lc));
    }

    @Test
    void scribeLocksACellAfterEveryThirdAttack() {
        var cm = combat(1, 50, 1, 1, 60, new EnemyTraits(List.of(), 0, 0, 3));
        assertTrue(cm.drink(PotionType.MANA).stream().noneMatch(e -> e instanceof CombatEvent.CellLocked));
        assertTrue(cm.drink(PotionType.MANA).stream().noneMatch(e -> e instanceof CombatEvent.CellLocked));
        assertTrue(cm.drink(PotionType.MANA).stream().anyMatch(e -> e instanceof CombatEvent.CellLocked));
    }

    @Test
    void potionsApplyTheirEffectAndCostAMove() {
        var cm = combat(1, 50, 5, 3, 40);
        assertEquals(new CombatEvent.PotionDrunk(PotionType.HEALING, 15), cm.drink(PotionType.HEALING).get(0));
        assertEquals(55, cm.playerHp());
        assertEquals(2, cm.counter());
        cm.drink(PotionType.MANA);
        assertEquals(4, cm.mana());
        cm.drink(PotionType.REVEAL);
        int revealed = 0;
        for (int r = 0; r < 2; r++) for (int c = 0; c < 2; c++) if (cm.puzzle().isRevealed(r, c)) revealed++;
        assertEquals(2, revealed);
    }

    @Test
    void chestCursePlacesBurnsOnTheFirstGrid() {
        var library = Fixtures.library(Fixtures.square("a"));
        var foe = new Foe("test", EnemyTier.STANDARD, 50, 5, 3, EnemyTraits.NONE, "test", List.of());
        var cm = new CombatManager(setup(3, foe, library, 60, 2));
        assertEquals(2, cm.puzzle().burnCount());
        assertEquals(2, cm.openingEvents().size());
    }

    private static List<String> transcript(long seed) {
        var cm = combat(seed, 500, 5, 2, 60);
        var out = new ArrayList<String>();
        for (int grid = 0; grid < 2; grid++) {
            out.add(cm.puzzle().encounter().puzzleId() + cm.puzzle().slots());
            enter(cm, "AB", "XY");
            enter(cm, "AB", "AB");
            out.add(enter(cm, "CD", "CD").toString() + cm.enemyHp() + "/" + cm.playerHp() + "/" + cm.mana());
        }
        return out;
    }
}
