package com.isolscross.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
        var library = new EncounterLibrary(GRIDS);
        var rng = new SeededRng(4);
        var ids = new HashSet<String>();
        for (int i = 0; i < 3; i++) ids.add(library.next(rng, Set.of(1), GridTier.STANDARD).puzzleId());
        assertEquals(3, ids.size());
        assertThrows(IllegalStateException.class, () -> library.next(rng, Set.of(1), GridTier.STANDARD));
    }

    @Test
    void pinnedEncounterComesNextWithoutDrawing() {
        var library = new EncounterLibrary(GRIDS);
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
        var library = new EncounterLibrary(GRIDS);
        library.pinNext("missing");
        var rng = new SeededRng(1);
        var first = library.next(rng, Set.of(1), GridTier.STANDARD);
        library.pinNext(first.puzzleId());
        assertNotEquals(first.puzzleId(), library.next(rng, Set.of(1), GridTier.STANDARD).puzzleId());
    }

    @Test
    void runLibraryRecordsUsedIdsInTheRun() throws Exception {
        var run = new RunState(3, RunStateTest.loadRules(), 60, DifficultyLevel.NORMAL);
        var library = new EncounterLibrary(GRIDS, run);
        var picked = library.next(run.rng(), run.difficultyTiers(), GridTier.STANDARD).puzzleId();
        assertEquals(Set.of(picked), run.usedEncounters());
        assertEquals(List.of(picked), run.snapshot().usedEncounters());
        var again = new EncounterLibrary(GRIDS, run);
        for (int i = 0; i < 2; i++) {
            assertNotEquals(picked, again.next(run.rng(), Set.of(1), GridTier.STANDARD).puzzleId());
        }
    }
}
