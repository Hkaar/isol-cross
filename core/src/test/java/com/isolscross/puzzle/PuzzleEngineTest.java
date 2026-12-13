// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import static com.isolscross.puzzle.ActionType.ATTACK;
import static com.isolscross.puzzle.ActionType.MANA;
import static com.isolscross.puzzle.ActionType.RECOVER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.error.InvalidMoveException;
import com.isolscross.puzzle.PuzzleEngine.ActionShares;
import com.isolscross.puzzle.PuzzleEngine.Completion;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PuzzleEngineTest {
    static final ActionShares SHARES = new ActionShares(0.25, 0.25);
    static final List<ActionType> SPEC_TYPES = List.of(ATTACK, RECOVER, ATTACK, MANA, ATTACK, ATTACK);

    static void typeWord(PuzzleEngine p, Slot s, String letters) {
        p.selectSlot(s);
        for (char ch : letters.toCharArray()) p.type(ch);
    }

    static Slot find(PuzzleEngine p, String answer) {
        return p.slots().stream().filter(s -> s.answer().equals(answer)).findFirst().orElseThrow();
    }

    @Test
    void everyGridGetsEachTypeWithAttackMajority() {
        for (int n = 3; n <= 10; n++) {
            for (long seed = 0; seed < 50; seed++) {
                var types = PuzzleEngine.assignTypes(n, new SeededRng(seed), SHARES);
                assertEquals(n, types.size());
                for (var t : ActionType.values()) assertTrue(types.contains(t), n + " words missing " + t);
            }
        }
        var six = PuzzleEngine.assignTypes(6, new SeededRng(1), SHARES);
        assertEquals(4, Collections.frequency(six, ATTACK));
        var eight = PuzzleEngine.assignTypes(8, new SeededRng(1), SHARES);
        assertEquals(List.of(4, 2, 2), List.of(Collections.frequency(eight, ATTACK),
                Collections.frequency(eight, RECOVER), Collections.frequency(eight, MANA)));
    }

    @Test
    void sameSeedAssignsSameTypes() {
        var a = PuzzleEngine.create(Fixtures.spec(), new SeededRng(42), SHARES);
        var b = PuzzleEngine.create(Fixtures.spec(), new SeededRng(42), SHARES);
        assertEquals(a.slots(), b.slots());
    }

    @Test
    void correctWordLocksAndCountsSolvedCrossings() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "CAT"), "CAT");
        assertTrue(p.canSubmit());
        var first = p.submit();
        assertTrue(first.correct());
        assertEquals(List.of(new Completion(find(p, "CAT"), 0, false)), first.completions());
        assertTrue(p.isSolvedCell(0, 2));

        typeWord(p, find(p, "TREE"), "REE"); // T is locked; the cursor skips it
        var second = p.submit();
        assertTrue(second.correct());
        assertEquals(1, second.completions().get(0).crossings());
    }

    @Test
    void wrongWordClearsOnlyUnlockedLetters() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "CAT"), "CAT");
        p.submit();
        var car = find(p, "CAR");
        typeWord(p, car, "XY");
        var sub = p.submit();
        assertFalse(sub.correct());
        assertEquals('C', p.entry(0, 0));
        assertEquals(0, p.entry(1, 0));
        assertEquals(0, p.entry(2, 0));
        assertFalse(p.isSolved(car));
    }

    @Test
    void wrongWordLocksLettersInTheRightPosition() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        var tree = find(p, "TREE");
        typeWord(p, tree, "TAEB");
        var sub = p.submit();
        assertFalse(sub.correct());
        assertEquals(2, sub.lettersLocked());
        assertEquals(List.of(), sub.completions());
        assertTrue(p.isRevealed(0, 2));
        assertTrue(p.isRevealed(2, 2));
        assertEquals('T', p.entry(0, 2));
        assertEquals('E', p.entry(2, 2));
        assertEquals(0, p.entry(1, 2));
        assertEquals(0, p.entry(3, 2));
        assertEquals(1, p.wrongGuesses(tree));
        assertEquals(tree, p.activeSlot());
    }

    @Test
    void wrongWordThatFixesACrossingAutoCompletesIt() {
        var p = Fixtures.engine(Fixtures.square("sq"), List.of(ATTACK, RECOVER, ATTACK, MANA));
        p.revealCell(new PuzzleEngine.Cell(0, 1));
        typeWord(p, find(p, "AC"), "AX");
        var sub = p.submit();
        assertFalse(sub.correct());
        assertEquals(List.of(new Completion(find(p, "AB"), 0, true)), sub.completions());
        assertTrue(p.isSolved(find(p, "AB")));
        assertFalse(p.isSolved(find(p, "AC")));
    }

    @Test
    void hintCellsPreferEmptyUnfixedCells() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        var cat = find(p, "CAT");
        typeWord(p, cat, "CX");
        assertEquals(List.of(new PuzzleEngine.Cell(0, 2)), p.hintCells(cat));
        typeWord(p, cat, "XYZ");
        assertEquals(3, p.hintCells(cat).size());
        p.revealCell(new PuzzleEngine.Cell(0, 0));
        assertEquals(List.of(new PuzzleEngine.Cell(0, 1), new PuzzleEngine.Cell(0, 2)), p.hintCells(cat));
    }

    @Test
    void cannotSubmitUntilEveryCellIsFilled() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "CAT"), "CA");
        assertFalse(p.canSubmit());
    }

    @Test
    void submittingAnIncompleteWordThrowsInvalidMove() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "CAT"), "CA");
        assertThrows(InvalidMoveException.class, p::submit);
    }

    @Test
    void wordsFilledByCrossingsAutoComplete() {
        var p = Fixtures.engine(Fixtures.square("sq"), List.of(ATTACK, RECOVER, ATTACK, MANA));
        typeWord(p, find(p, "AB"), "AB");
        p.submit();
        typeWord(p, find(p, "CD"), "CD");
        var sub = p.submit();
        assertEquals(List.of(
                new Completion(find(p, "CD"), 0, false),
                new Completion(find(p, "AC"), 2, true),
                new Completion(find(p, "BD"), 2, true)), sub.completions());
        assertTrue(p.allSolved());
    }

    @Test
    void locksOpenWhenEveryUnsolvedWordIsBlocked() {
        var p = Fixtures.engine(Fixtures.square("sq"), List.of(ATTACK, RECOVER, ATTACK, MANA));
        typeWord(p, find(p, "AB"), "AB");
        p.submit();
        var rng = new SeededRng(1);
        p.placeLock(rng, 3);
        assertEquals(0, p.releaseLocksIfStuck());
        p.placeLock(rng, 3);
        assertEquals(2, p.releaseLocksIfStuck());
        assertEquals(0, p.lockMoves(1, 0) + p.lockMoves(1, 1));
    }

    @Test
    void typingTheWholeWordStepsOverLockedLetters() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "CAT"), "CAT");
        p.submit();
        typeWord(p, find(p, "TREE"), "TREE");
        assertTrue(p.submit().correct());
    }

    @Test
    void typingOnlyTheMissingLettersSkipsLockedOnes() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "RUN"), "RUN");
        p.submit();
        typeWord(p, find(p, "EAT"), "EAT");
        p.submit();
        typeWord(p, find(p, "NOT"), "O"); // N and T are locked
        assertTrue(p.submit().correct());
    }

    @Test
    void clickingTheCursorCellTogglesDirection() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        assertEquals(Direction.ACROSS, p.direction()); // cursor starts on 1-Across
        p.select(0, 0);
        assertEquals(Direction.DOWN, p.direction());
        p.select(0, 0);
        assertEquals(Direction.ACROSS, p.direction());
        p.select(2, 4); // only in NOT: switches to down
        assertEquals("NOT", p.activeSlot().answer());
    }

    @Test
    void backspaceClearsThenStepsBack() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        typeWord(p, find(p, "CAT"), "CA");
        p.backspace(); // cursor on empty T cell: step back to A and clear it
        assertEquals(0, p.entry(0, 1));
        assertEquals('C', p.entry(0, 0));
    }

    static List<PuzzleEngine.Cell> criticals(PuzzleEngine p) {
        var out = new ArrayList<PuzzleEngine.Cell>();
        for (int r = 0; r < p.rows(); r++) {
            for (int c = 0; c < p.cols(); c++) if (p.isCritical(r, c)) out.add(new PuzzleEngine.Cell(r, c));
        }
        return out;
    }

    @Test
    void criticalTilesLandOnDistinctLetterCellsAndAreSeeded() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        var placed = p.placeCriticalTiles(new SeededRng(5), 3);
        assertEquals(3, Set.copyOf(placed).size());
        assertEquals(Set.copyOf(placed), Set.copyOf(criticals(p)));
        for (var c : placed) assertFalse(p.isBlack(c.row(), c.col()));
        var again = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        assertEquals(placed, again.placeCriticalTiles(new SeededRng(5), 3));
        var positions = new HashSet<List<PuzzleEngine.Cell>>();
        for (long seed = 0; seed < 20; seed++) {
            positions.add(Fixtures.engine(Fixtures.spec(), SPEC_TYPES).placeCriticalTiles(new SeededRng(seed), 1));
        }
        assertTrue(positions.size() > 1);
    }

    @Test
    void wordsThroughACriticalTileAreCritical() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        for (long seed = 0; ; seed++) {
            var probe = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
            var cell = probe.placeCriticalTiles(new SeededRng(seed), 1).get(0);
            if (cell.row() == 0 && cell.col() == 0) {
                p.placeCriticalTiles(new SeededRng(seed), 1);
                break;
            }
        }
        assertTrue(p.crossesCritical(find(p, "CAT")));
        assertTrue(p.crossesCritical(find(p, "CAR")));
        assertFalse(p.crossesCritical(find(p, "RUN")));
    }

    @Test
    void clueOverridesAreKeptPerSlot() {
        var p = Fixtures.engine(Fixtures.spec(), SPEC_TYPES);
        var cat = find(p, "CAT");
        String original = cat.clue();
        p.setClue(cat, "Mouser");
        assertEquals("Mouser", p.clueOf(cat));
        assertEquals(original, cat.clue());
        assertEquals(find(p, "RUN").clue(), p.clueOf(find(p, "RUN")));
    }

    @Test
    void openCrossingsAreEmptyCellsSharedByTwoWords() {
        var p = Fixtures.engine(Fixtures.ring("r"), List.of(ATTACK, ATTACK, RECOVER, MANA));
        assertEquals(List.of(new PuzzleEngine.Cell(0, 0), new PuzzleEngine.Cell(0, 5), new PuzzleEngine.Cell(5, 0),
                new PuzzleEngine.Cell(5, 5)), p.openCrossings());
        p.revealCell(new PuzzleEngine.Cell(0, 5));
        assertTrue(p.isRevealed(0, 5));
        assertEquals('D', p.entry(0, 5));
        assertEquals(3, p.openCrossings().size());
    }
}
