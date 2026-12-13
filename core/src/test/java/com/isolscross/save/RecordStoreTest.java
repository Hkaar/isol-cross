// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.puzzle.Direction;
import com.isolscross.run.DifficultyLevel;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecordStoreTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    private Connection conn;
    private RecordStore store;

    @BeforeEach
    void open() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        store = new RecordStore(conn, CLOCK);
    }

    private static RecordStore.SolveEntry solve(int number, boolean swift) {
        return new RecordStore.SolveEntry(2, "puz", Direction.DOWN, number, 4.5, 1, 2, swift);
    }

    private long count(String sql) throws Exception {
        try (var st = conn.createStatement(); var rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void migrationIsVersionedAndNonDestructive() throws Exception {
        assertEquals(1, count("PRAGMA user_version"));
        store.beginRun(1, DifficultyLevel.NORMAL, 7);
        new RecordStore(conn, CLOCK);
        assertEquals(1, count("PRAGMA user_version"));
        assertEquals(1, count("SELECT COUNT(*) FROM runs"));

        conn.createStatement().execute("PRAGMA user_version = 2");
        assertThrows(IllegalStateException.class, () -> new RecordStore(conn, CLOCK));
    }

    @Test
    void beginRunIsOpenAndASecondBeginAbandonsTheFirst() throws Exception {
        long first = store.beginRun(1, DifficultyLevel.NORMAL, 7);
        assertEquals(first, store.openRunId(1).getAsLong());
        assertTrue(store.openRunId(2).isEmpty());

        long second = store.beginRun(1, DifficultyLevel.NORMAL, 8);
        assertEquals(second, store.openRunId(1).getAsLong());
        assertEquals(1, count("SELECT COUNT(*) FROM runs WHERE id = " + first
                + " AND ended_at IS NOT NULL AND cause_of_death = 'abandoned'"));
    }

    @Test
    void bestRecordsCountOnlyEndedRunsPerDifficulty() {
        long run = store.beginRun(1, DifficultyLevel.NORMAL, 1);
        assertEquals(BestRecords.NONE, store.bestRecords(DifficultyLevel.NORMAL));
        store.completeRun(run, 3, 900, "bone_acolyte", List.of());
        assertEquals(new BestRecords(3, 900), store.bestRecords(DifficultyLevel.NORMAL));

        store.completeRun(store.beginRun(2, DifficultyLevel.NORMAL, 2), 5, 400, "x", List.of());
        assertEquals(new BestRecords(5, 900), store.bestRecords(DifficultyLevel.NORMAL));
        assertEquals(BestRecords.NONE, store.bestRecords(DifficultyLevel.HARD));
    }

    @Test
    void completeRunWritesSolveRows() throws Exception {
        long run = store.beginRun(1, DifficultyLevel.EASY, 1);
        store.completeRun(run, 2, 10, "x", List.of(solve(1, true), solve(2, false)));
        assertEquals(2, count("SELECT COUNT(*) FROM solve_log WHERE run_id = " + run));
        assertEquals(1, count("SELECT COUNT(*) FROM solve_log WHERE swift = 1 AND direction = 'down' AND number = 1"));
        assertEquals(1, count("SELECT COUNT(*) FROM solve_log WHERE swift = 0 AND number = 2"));
    }

    @Test
    void completeRunIsAtomic() throws Exception {
        long run = store.beginRun(1, DifficultyLevel.NORMAL, 1);
        store.completeRun(run, 1, 1, "x", List.of());
        assertThrows(IllegalStateException.class, () -> store.completeRun(run, 9, 9, "y", List.of(solve(1, false))));
        assertEquals(0, count("SELECT COUNT(*) FROM solve_log"));
        assertEquals(1, count("SELECT deepest_floor FROM runs WHERE id = " + run));
    }

    @Test
    void abandonCompletesTheOpenRunAndCountsTowardBest() throws Exception {
        store.abandonRun(1, 4, 50);
        assertEquals(0, count("SELECT COUNT(*) FROM runs"));

        store.beginRun(1, DifficultyLevel.NORMAL, 1);
        store.abandonRun(1, 4, 50);
        assertTrue(store.openRunId(1).isEmpty());
        assertEquals(1, count("SELECT COUNT(*) FROM runs WHERE cause_of_death = 'abandoned' AND score = 50"));
        assertEquals(new BestRecords(4, 50), store.bestRecords(DifficultyLevel.NORMAL));
    }

    @Test
    void clearCompletedRunsKeepsTheOpenRun() throws Exception {
        store.completeRun(store.beginRun(1, DifficultyLevel.NORMAL, 1), 2, 5, "x", List.of(solve(1, false)));
        long open = store.beginRun(2, DifficultyLevel.NORMAL, 2);
        store.logSolves(open, List.of(solve(2, false)));
        store.clearCompletedRuns();
        assertEquals(1, count("SELECT COUNT(*) FROM runs"));
        assertEquals(open, store.openRunId(2).getAsLong());
        assertEquals(1, count("SELECT COUNT(*) FROM solve_log WHERE run_id = " + open));
        assertEquals(1, count("SELECT COUNT(*) FROM solve_log"));
        assertEquals(BestRecords.NONE, store.bestRecords(DifficultyLevel.NORMAL));
    }
}
