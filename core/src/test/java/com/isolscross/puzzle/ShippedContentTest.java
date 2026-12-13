// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.isolscross.run.GridTier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** The generated content.db (git-ignored; skipped when the pipeline has not run) is complete and valid. */
class ShippedContentTest {
    private static final Path DB = Path.of("..", "assets", "data", "content.db");
    private static final Path TUTORIAL = Path.of("..", "assets", "data", "tutorial.json");

    @Test
    void everyPuzzleLoadsAndValidates() {
        Assumptions.assumeTrue(Files.exists(DB));
        try (var store = ContentStore.open(DB)) {
            var ids = store.puzzleIds();
            assertFalse(ids.isEmpty());
            for (var id : ids) {
                var encounter = store.encounter(id).orElseThrow();
                assertEquals(List.of(), EncounterValidator.validate(encounter), id);
            }
        }
    }

    @Test
    void tutorialPuzzleExists() throws Exception {
        Assumptions.assumeTrue(Files.exists(DB));
        var id = new JsonReader().parse(Files.readString(TUTORIAL)).getString("puzzle_id");
        try (var store = ContentStore.open(DB)) {
            assertTrue(store.encounter(id).isPresent(), id);
        }
    }

    @Test
    void everyDifficultyHasStandardAndEliteGrids() {
        Assumptions.assumeTrue(Files.exists(DB));
        try (var store = ContentStore.open(DB)) {
            for (int difficulty = 1; difficulty <= 4; difficulty++) {
                for (var tier : new GridTier[] {GridTier.STANDARD, GridTier.ELITE}) {
                    assertFalse(store.puzzleIds(Set.of(difficulty), tier.minSize(), tier.maxSize()).isEmpty(),
                            "difficulty " + difficulty + " " + tier);
                }
            }
        }
    }
}
