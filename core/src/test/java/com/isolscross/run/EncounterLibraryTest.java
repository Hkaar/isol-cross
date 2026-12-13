// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.puzzle.ClueEntry;
import com.isolscross.puzzle.ContentDb;
import com.isolscross.puzzle.Encounter;
import com.isolscross.puzzle.Fixtures;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EncounterLibraryTest {
    static final List<Encounter> GRIDS = List.of(Fixtures.square("a"), Fixtures.square("b"), Fixtures.square("c"));

    @Test
    void neverRepeatsAGrid() {
        var library = Fixtures.library(GRIDS.toArray(Encounter[]::new));
        var rng = new SeededRng(4);
        var ids = new HashSet<String>();
        for (int i = 0; i < 3; i++) ids.add(library.next(rng, Set.of(1), GridTier.STANDARD).puzzleId());
        assertEquals(3, ids.size());
        assertThrows(IllegalStateException.class, () -> library.next(rng, Set.of(1), GridTier.STANDARD));
    }

    @Test
    void pinnedEncounterComesNextWithoutDrawing() {
        var library = Fixtures.library(GRIDS.toArray(Encounter[]::new));
        var rng = new SeededRng(9);
        long before = rng.state();
        library.pinNext("b");
        assertEquals("b", library.next(rng, Set.of(4), GridTier.ELITE).puzzleId());
        assertEquals(before, rng.state());
        var normal = library.next(rng, Set.of(1), GridTier.STANDARD);
        assertNotEquals(before, rng.state());
        assertNotEquals("b", normal.puzzleId());
    }

    @Test
    void unusablePinFallsBackToANormalDraw() {
        var library = Fixtures.library(GRIDS.toArray(Encounter[]::new));
        library.pinNext("missing");
        var rng = new SeededRng(1);
        var first = library.next(rng, Set.of(1), GridTier.STANDARD);
        library.pinNext(first.puzzleId());
        assertNotEquals(first.puzzleId(), library.next(rng, Set.of(1), GridTier.STANDARD).puzzleId());
    }

    @Test
    void runLibraryRecordsUsedIdsInTheRun() throws Exception {
        var run = new RunState(3, RunStateTest.loadRules(), 60, DifficultyLevel.NORMAL);
        var library = Fixtures.library(GRIDS, run);
        var picked = library.next(run.rng(), run.difficultyTiers(), GridTier.STANDARD).puzzleId();
        assertEquals(Set.of(picked), run.usedEncounters());
        assertEquals(List.of(picked), run.snapshot().usedEncounters());
        var again = Fixtures.library(GRIDS, run);
        for (int i = 0; i < 2; i++) {
            assertNotEquals(picked, again.next(run.rng(), Set.of(1), GridTier.STANDARD).puzzleId());
        }
    }

    @Test
    void tiersFilterBySize() {
        var small = Fixtures.square("small");
        var ring = Fixtures.ring("ring");
        var library = Fixtures.library(small, ring);
        assertEquals("ring", library.next(new SeededRng(1), Set.of(1), GridTier.BOSS).puzzleId());
        assertEquals("small", library.next(new SeededRng(1), Set.of(1), GridTier.STANDARD).puzzleId());
        assertThrows(IllegalStateException.class, () -> library.next(new SeededRng(1), Set.of(1), GridTier.ELITE));
    }

    @Test
    void invalidEncounterInTheStoreIsRejectedWhenDrawn() {
        var good = Fixtures.square("bad");
        var wrong = new Encounter("bad", 2, 2, 1, good.layout(),
                List.of(new ClueEntry(9, 0, 0, "AB", "First pair"), good.across().get(1)), good.down());
        var library = new EncounterLibrary(ContentDb.store(wrong));
        var ex = assertThrows(IllegalStateException.class,
                () -> library.next(new SeededRng(1), Set.of(1), GridTier.STANDARD));
        assertTrue(ex.getMessage().startsWith("Invalid encounter"));
    }
}
