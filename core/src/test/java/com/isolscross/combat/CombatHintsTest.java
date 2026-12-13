// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static com.isolscross.combat.CombatManagerTest.NO_CRITS;
import static com.isolscross.combat.CombatManagerTest.difficulty;
import static com.isolscross.combat.CombatManagerTest.enter;
import static com.isolscross.combat.CombatManagerTest.slot;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.CombatEvent.HintFailed;
import com.isolscross.items.Loadout;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.puzzle.Fixtures;
import com.isolscross.puzzle.PuzzleEngine.Cell;
import com.isolscross.run.Difficulty;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.SeededRng;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Hints, idle assist, per-letter feedback and Swift in combat (spec §3.2, §3.8, §4.7). */
class CombatHintsTest {
    static final Difficulty NORMAL = difficulty(DifficultyLevel.NORMAL);
    static final Difficulty EASY = difficulty(DifficultyLevel.EASY);

    static CombatManager fight(long seed, EncounterLibrary library, Difficulty d, ClueBank bank, ManualClock clock) {
        var foe = new Foe("test", EnemyTier.STANDARD, 50, 5, 9, EnemyTraits.NONE, "test", List.of());
        return new CombatManager(new CombatSetup(CombatManagerTest.balance(), foe, library, new SeededRng(seed), 60, 0,
                Set.of(1), Loadout.EMPTY, NO_CRITS, bank, d, clock));
    }

    static CombatManager squares(Difficulty d, ClueBank bank, ManualClock clock) {
        return fight(1, CombatManagerTest.squares(), d, bank, clock);
    }

    static CombatManager rings(long seed, Difficulty d, ManualClock clock) {
        return fight(seed, CombatItemsTest.rings(), d, ClueBank.EMPTY, clock);
    }

    static int revealed(CombatManager cm) {
        var p = cm.puzzle();
        int n = 0;
        for (int r = 0; r < p.rows(); r++) for (int c = 0; c < p.cols(); c++) if (p.isRevealed(r, c)) n++;
        return n;
    }

    @Test
    void hintsEscalateAndAreNotMoves() {
        var bank = Fixtures.bank(Map.of("AB", List.of("Alpha start")));
        var cm = squares(EASY, bank, new ManualClock());
        var ab = slot(cm, "AB");
        cm.puzzle().selectSlot(ab);
        assertEquals(3, cm.hintCharges());

        assertEquals(List.of(new CombatEvent.HintUsed(ab, false, 2), new CombatEvent.HintClue(ab, "Alpha start")),
                cm.useHint());
        assertEquals("Alpha start", cm.puzzle().clueOf(ab));

        assertEquals(List.of(new CombatEvent.HintUsed(ab, false, 1), new CombatEvent.LetterRevealed(new Cell(0, 0))),
                cm.useHint());

        var third = cm.useHint();
        assertEquals(new CombatEvent.HintUsed(ab, false, 0), third.get(0));
        assertEquals(new CombatEvent.LetterRevealed(new Cell(0, 1)), third.get(1));
        // Both letters are now fixed, so AB auto-completes at half output; still no move.
        var done = (CombatEvent.WordCompleted) third.get(2);
        assertEquals(ab, done.slot());
        assertTrue(done.autoCompleted());
        assertFalse(done.swift());
        int full = OutputCalculator.output(cm.balance(), ab.type(), 2, 0, false, 0.25, 0, false, false);
        assertEquals(full / 2, done.amount());
        assertTrue(cm.puzzle().isSolved(ab));
        assertEquals(9, cm.counter());
    }

    @Test
    void withoutAnAlternateClueTheFirstHintRevealsTheFirstLetter() {
        var cm = squares(NORMAL, ClueBank.EMPTY, new ManualClock());
        var cd = slot(cm, "CD");
        cm.puzzle().selectSlot(cd);
        assertEquals(List.of(new CombatEvent.HintUsed(cd, false, 1), new CombatEvent.LetterRevealed(new Cell(1, 0))),
                cm.useHint());
        assertEquals(1, cm.puzzle().hintsUsed(cd));
    }

    @Test
    void laterHintsRevealARandomLetterOfTheWord() {
        var cm = rings(2, EASY, new ManualClock());
        var abound = slot(cm, "ABOUND");
        cm.puzzle().selectSlot(abound);
        cm.useHint();
        cm.useHint();
        var events = cm.useHint();
        var cell = ((CombatEvent.LetterRevealed) events.get(1)).cell();
        assertEquals(0, cell.row());
        assertTrue(cell.col() > 0 && cell.col() < 6);
        assertEquals(3, revealed(cm));
    }

    @Test
    void hintsLeaveLockTimersAlone() {
        var cm = rings(3, NORMAL, new ManualClock());
        var lock = cm.puzzle().placeLock(new SeededRng(1), 3);
        cm.puzzle().selectSlot(slot(cm, "STRONG"));
        cm.useHint();
        assertEquals(3, cm.puzzle().lockMoves(lock.row(), lock.col()));
        assertEquals(9, cm.counter());
    }

    @Test
    void idleAssistMakesTheNextHintFreeEvenWithoutCharges() {
        var clock = new ManualClock();
        var cm = rings(4, NORMAL, clock);
        var abound = slot(cm, "ABOUND");
        cm.puzzle().selectSlot(abound);
        cm.useHint();
        cm.useHint();
        assertEquals(0, cm.hintCharges());
        assertFalse(cm.hintAvailable());

        clock.advance(24.9);
        assertEquals(List.of(new HintFailed(HintFailed.Reason.NO_CHARGES)), cm.useHint());
        assertEquals(2, revealed(cm));
        assertEquals(2, cm.puzzle().hintsUsed(abound));

        clock.advance(0.1);
        assertTrue(cm.freeHintReady());
        assertEquals(new CombatEvent.HintUsed(abound, true, 0), cm.useHint().get(0));
        assertEquals(3, revealed(cm));
        assertFalse(cm.freeHintReady()); // using the free hint restarts the wait
        assertEquals(9, cm.counter());
    }

    @Test
    void solvingAWordRestartsTheIdleWait() {
        var clock = new ManualClock();
        var cm = rings(5, NORMAL, clock);
        clock.advance(20);
        enter(cm, "STRONG", "STRONG");
        clock.advance(10);
        assertFalse(cm.freeHintReady());
        clock.advance(15);
        assertTrue(cm.freeHintReady());
    }

    @Test
    void veryHardHasNoHintsAndNoIdleAssist() {
        var clock = new ManualClock();
        var cm = rings(6, difficulty(DifficultyLevel.VERY_HARD), clock);
        clock.advance(1000);
        assertFalse(cm.hintAvailable());
        assertEquals(List.of(new HintFailed(HintFailed.Reason.NO_CHARGES)), cm.useHint());
    }

    @Test
    void hintOnASolvedWordFailsWithoutSpending() {
        var cm = rings(7, NORMAL, new ManualClock());
        enter(cm, "STRONG", "STRONG");
        cm.puzzle().selectSlot(slot(cm, "STRONG"));
        assertEquals(List.of(new HintFailed(HintFailed.Reason.NO_TARGET)), cm.useHint());
        assertEquals(2, cm.hintCharges());
    }

    @Test
    void sameSeedAndHintsRevealTheSameCells() {
        var a = rings(11, EASY, new ManualClock());
        var b = rings(11, EASY, new ManualClock());
        for (var cm : List.of(a, b)) cm.puzzle().selectSlot(slot(cm, "DOTING"));
        for (int i = 0; i < 3; i++) assertEquals(a.useHint(), b.useHint());
    }

    @Test
    void wrongGuessLocksRightLettersAndCanAutoCompleteACrossing() {
        var cm = squares(NORMAL, ClueBank.EMPTY, new ManualClock());
        cm.puzzle().revealCell(new Cell(0, 1)); // B
        var events = enter(cm, "AC", "AX");
        assertEquals(new CombatEvent.WordWrong(slot(cm, "AC")), events.get(0));
        assertEquals(new CombatEvent.LettersLocked(slot(cm, "AC"), 1), events.get(1));
        var auto = (CombatEvent.WordCompleted) events.get(2);
        assertEquals(slot(cm, "AB"), auto.slot());
        assertTrue(auto.autoCompleted());
        assertTrue(cm.puzzle().isRevealed(0, 0));
        assertEquals(0, cm.puzzle().entry(1, 0));
        assertEquals(8, cm.counter()); // the wrong guess is one move; the auto-completion is free
    }

    @Test
    void swiftRewardsQuickUnhintedSolvesOnEasyLevels() {
        var clock = new ManualClock();
        var cm = squares(EASY, ClueBank.EMPTY, clock);
        clock.advance(9);
        var quick = (CombatEvent.WordCompleted) enter(cm, "AB", "AB").get(0);
        assertTrue(quick.swift());
        assertEquals(OutputCalculator.output(cm.balance(), quick.slot().type(), 2, 0, false, 0.25, 0, true, false),
                quick.amount());

        clock.advance(11);
        var slow = enter(cm, "CD", "CD");
        assertFalse(((CombatEvent.WordCompleted) slow.get(0)).swift());
        assertTrue(slow.stream().anyMatch(e -> e instanceof CombatEvent.GridExhausted));

        var ab = slot(cm, "AB");
        cm.puzzle().selectSlot(ab);
        cm.useHint();
        var hinted = (CombatEvent.WordCompleted) enter(cm, "AB", "B").get(0);
        assertEquals(ab, hinted.slot());
        assertFalse(hinted.swift());
    }

    @Test
    void normalLevelHasNoSwift() {
        var cm = squares(NORMAL, ClueBank.EMPTY, new ManualClock());
        assertFalse(((CombatEvent.WordCompleted) enter(cm, "AB", "AB").get(0)).swift());
    }

    @Test
    void everyCompletedWordIsTimed() {
        var clock = new ManualClock();
        var cm = squares(NORMAL, ClueBank.EMPTY, clock);
        enter(cm, "AB", "XY");
        clock.advance(7.5);
        var events = enter(cm, "AB", "AB");
        assertEquals(new CombatEvent.WordTimed(cm.puzzle().encounter().puzzleId(), slot(cm, "AB"), 7.5, 1, 0, false),
                events.get(1));
    }
}
