// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ContentStoreTest {
    private static Encounter grid(String id, int size, int difficulty) {
        var layout = new String[size][size];
        for (var row : layout) java.util.Arrays.fill(row, "#");
        return new Encounter(id, size, size, difficulty, layout, List.of(), List.of());
    }

    @Test
    void encounterRoundTripsTheSpecExample() {
        var expected = Fixtures.spec();
        var actual = ContentDb.store(expected).encounter(expected.puzzleId()).orElseThrow();
        assertEquals(expected.puzzleId(), actual.puzzleId());
        assertEquals(expected.rows(), actual.rows());
        assertEquals(expected.cols(), actual.cols());
        assertEquals(expected.difficulty(), actual.difficulty());
        assertEquals(expected.layout().length, actual.layout().length);
        for (int r = 0; r < expected.layout().length; r++) assertArrayEquals(expected.layout()[r], actual.layout()[r]);
        assertEquals(expected.across(), actual.across());
        assertEquals(expected.down(), actual.down());
    }

    @Test
    void unknownPuzzleIsEmpty() {
        assertTrue(ContentDb.store(Fixtures.spec()).encounter("missing").isEmpty());
    }

    @Test
    void puzzleIdsFilterByDifficultyAndSize() {
        var store = ContentDb.store(grid("small", 2, 1), grid("six1", 6, 1), grid("six3", 6, 3), grid("seven4", 7, 4));
        assertEquals(List.of("six1", "small"), store.puzzleIds(Set.of(1), 0, 6));
        assertEquals(List.of("seven4"), store.puzzleIds(Set.of(4), 7, Integer.MAX_VALUE));
        assertEquals(List.of("seven4", "six3"), store.puzzleIds(Set.of(3, 4), 6, 7));
        assertEquals(List.of(), store.puzzleIds(Set.of(), 0, Integer.MAX_VALUE));
        assertEquals(List.of("seven4", "six1", "six3", "small"), store.puzzleIds());
    }

    @Test
    void cluesRankByUsesThenLengthThenAlphabet() throws Exception {
        var conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        ContentDb.create(conn);
        ContentDb.insertClue(conn, "AB", "Zzzzz", 1);
        ContentDb.insertClue(conn, "AB", "Cc", 3);
        ContentDb.insertClue(conn, "AB", "A", 3);
        ContentDb.insertClue(conn, "AB", "Bb", 3);
        var store = new ContentStore(conn);
        assertEquals(List.of("A", "Bb", "Cc", "Zzzzz"), store.clues("AB"));
        assertEquals(List.of(), store.clues("XY"));
    }

    @Test
    void wrongSchemaVersionIsRejected() throws Exception {
        var conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        ContentDb.create(conn);
        conn.createStatement().execute("PRAGMA user_version = 2");
        var ex = assertThrows(IllegalStateException.class, () -> new ContentStore(conn));
        assertTrue(ex.getMessage().contains("regenerate"));
    }

    @Test
    void missingFileExplainsHowToGenerateIt() {
        var ex = assertThrows(IllegalStateException.class, () -> ContentStore.open(Path.of("nope.db")));
        assertTrue(ex.getMessage().contains("isols_pipeline"));
    }

    @Test
    void cluesFromTheTestHelperKeepTheirOrder() {
        var store = ContentDb.store(List.of(), Map.of("CAT", List.of("Feline pet", "Tom, e.g.", "Mouser")));
        assertEquals(List.of("Feline pet", "Tom, e.g.", "Mouser"), store.clues("CAT"));
    }
}
