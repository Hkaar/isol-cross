// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import com.isolscross.puzzle.Direction;
import com.isolscross.run.DifficultyLevel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;

/**
 * Reads and writes player.db (spec §5.6): runs, the solve log and the best-records view. All player SQL lives
 * here; data stays local. Migrations only ever add to the schema.
 */
public final class RecordStore implements AutoCloseable {
    public static final int SCHEMA_VERSION = 1;
    /** {@code cause_of_death} of a run ended by deleting its slot. */
    public static final String ABANDONED = "abandoned";

    private static final String MIGRATION_1 = """
            CREATE TABLE runs (
                id INTEGER PRIMARY KEY,
                slot INTEGER NOT NULL CHECK (slot BETWEEN 1 AND 3),
                started_at TEXT NOT NULL,
                ended_at TEXT,
                difficulty TEXT NOT NULL,
                seed INTEGER NOT NULL,
                deepest_floor INTEGER NOT NULL DEFAULT 0,
                score INTEGER NOT NULL DEFAULT 0,
                cause_of_death TEXT
            );
            CREATE UNIQUE INDEX runs_open_slot ON runs(slot) WHERE ended_at IS NULL;
            CREATE TABLE solve_log (
                id INTEGER PRIMARY KEY,
                run_id INTEGER NOT NULL REFERENCES runs(id) ON DELETE CASCADE,
                floor INTEGER NOT NULL,
                puzzle_id TEXT NOT NULL,
                direction TEXT NOT NULL CHECK (direction IN ('across', 'down')),
                number INTEGER NOT NULL,
                seconds REAL NOT NULL,
                wrong_guesses INTEGER NOT NULL,
                hints_used INTEGER NOT NULL,
                swift INTEGER NOT NULL CHECK (swift IN (0, 1))
            );
            CREATE INDEX solve_log_by_run ON solve_log(run_id);
            CREATE VIEW best_records AS
                SELECT difficulty, MAX(deepest_floor) AS best_depth, MAX(score) AS best_score
                FROM runs WHERE ended_at IS NOT NULL GROUP BY difficulty;
            """;
    private static final List<String> MIGRATIONS = List.of(MIGRATION_1);

    /** One solved word (spec §3.8). */
    public record SolveEntry(int floor, String puzzleId, Direction direction, int number, double seconds,
                             int wrongGuesses, int hintsUsed, boolean swift) {}

    private interface SqlWork<T> {
        T run() throws SQLException;
    }

    private final Connection connection;
    private final Clock clock;

    /** Opens (creating, with its folder, if needed) and migrates the player database at {@code file}. */
    public static RecordStore open(Path file, Clock clock) {
        try {
            var parent = file.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            var conn = DriverManager.getConnection("jdbc:sqlite:" + file);
            try {
                return new RecordStore(conn, clock);
            } catch (RuntimeException e) {
                conn.close();
                throw e;
            }
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("player.db could not be opened", e);
        }
    }

    /** Takes ownership of {@code connection} and migrates it to {@link #SCHEMA_VERSION}. */
    public RecordStore(Connection connection, Clock clock) {
        this.connection = connection;
        this.clock = clock;
        try (var st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            throw failed(e);
        }
        migrate();
    }

    private void migrate() {
        try {
            int version;
            try (var st = connection.createStatement(); var rs = st.executeQuery("PRAGMA user_version")) {
                version = rs.next() ? rs.getInt(1) : 0;
            }
            if (version > SCHEMA_VERSION) throw new IllegalStateException("player.db is from a newer game version");
            for (int next = version + 1; next <= SCHEMA_VERSION; next++) {
                int target = next;
                inTransaction(() -> {
                    try (var st = connection.createStatement()) {
                        for (var statement : MIGRATIONS.get(target - 1).split(";\\s*\\n")) {
                            if (!statement.isBlank()) st.execute(statement);
                        }
                        // The version is a compile-time int; PRAGMA values cannot be bound.
                        st.execute("PRAGMA user_version = " + target);
                    }
                    return null;
                });
            }
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    /** Starts a run in {@code slot}, closing any stale open run there as abandoned. Returns its id. */
    public long beginRun(int slot, DifficultyLevel level, long seed) {
        return inTransaction(() -> {
            abandonOpen(slot, 0, 0);
            try (var ps = connection.prepareStatement(
                    "INSERT INTO runs (slot, started_at, difficulty, seed) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, slot);
                ps.setString(2, now());
                ps.setString(3, level.name());
                ps.setLong(4, seed);
                ps.executeUpdate();
                try (var keys = ps.getGeneratedKeys()) {
                    keys.next();
                    return keys.getLong(1);
                }
            }
        });
    }

    public OptionalLong openRunId(int slot) {
        try (var ps = connection.prepareStatement("SELECT id FROM runs WHERE slot = ? AND ended_at IS NULL")) {
            ps.setInt(1, slot);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? OptionalLong.of(rs.getLong(1)) : OptionalLong.empty();
            }
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    public void logSolves(long runId, List<SolveEntry> solves) {
        if (solves.isEmpty()) return;
        inTransaction(() -> {
            insertSolves(runId, solves);
            return null;
        });
    }

    /** Ends the open run {@code runId} and writes its last solves in one transaction. */
    public void completeRun(long runId, int deepestFloor, int score, String causeOfDeath,
                            List<SolveEntry> finalSolves) {
        inTransaction(() -> {
            try (var ps = connection.prepareStatement(
                    "UPDATE runs SET ended_at = ?, deepest_floor = ?, score = ?, cause_of_death = ?"
                            + " WHERE id = ? AND ended_at IS NULL")) {
                ps.setString(1, now());
                ps.setInt(2, deepestFloor);
                ps.setInt(3, score);
                ps.setString(4, causeOfDeath);
                ps.setLong(5, runId);
                if (ps.executeUpdate() != 1) throw new SQLException("run " + runId + " is not open");
            }
            insertSolves(runId, finalSolves);
            return null;
        });
    }

    /** Ends the open run in {@code slot} as abandoned (its slot was deleted); no open run is a no-op. */
    public void abandonRun(int slot, int deepestFloor, int score) {
        inTransaction(() -> {
            abandonOpen(slot, deepestFloor, score);
            return null;
        });
    }

    public BestRecords bestRecords(DifficultyLevel level) {
        try (var ps = connection.prepareStatement(
                "SELECT best_depth, best_score FROM best_records WHERE difficulty = ?")) {
            ps.setString(1, level.name());
            try (var rs = ps.executeQuery()) {
                return rs.next() ? new BestRecords(rs.getInt(1), rs.getInt(2)) : BestRecords.NONE;
            }
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    /** Deletes completed runs and their solve rows; an open run and its rows stay. */
    public void clearCompletedRuns() {
        inTransaction(() -> {
            try (var st = connection.createStatement()) {
                st.executeUpdate("DELETE FROM runs WHERE ended_at IS NOT NULL");
            }
            return null;
        });
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    private void abandonOpen(int slot, int deepestFloor, int score) throws SQLException {
        try (var ps = connection.prepareStatement(
                "UPDATE runs SET ended_at = ?, cause_of_death = ?, deepest_floor = ?, score = ?"
                        + " WHERE slot = ? AND ended_at IS NULL")) {
            ps.setString(1, now());
            ps.setString(2, ABANDONED);
            ps.setInt(3, deepestFloor);
            ps.setInt(4, score);
            ps.setInt(5, slot);
            ps.executeUpdate();
        }
    }

    private void insertSolves(long runId, List<SolveEntry> solves) throws SQLException {
        if (solves.isEmpty()) return;
        try (var ps = connection.prepareStatement(
                "INSERT INTO solve_log (run_id, floor, puzzle_id, direction, number, seconds, wrong_guesses,"
                        + " hints_used, swift) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            for (var s : solves) {
                ps.setLong(1, runId);
                ps.setInt(2, s.floor());
                ps.setString(3, s.puzzleId());
                ps.setString(4, s.direction().name().toLowerCase(Locale.ROOT));
                ps.setInt(5, s.number());
                ps.setDouble(6, s.seconds());
                ps.setInt(7, s.wrongGuesses());
                ps.setInt(8, s.hintsUsed());
                ps.setInt(9, s.swift() ? 1 : 0);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private String now() {
        return Instant.now(clock).toString();
    }

    private <T> T inTransaction(SqlWork<T> work) {
        try {
            connection.setAutoCommit(false);
            try {
                var result = work.run();
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    private static IllegalStateException failed(SQLException e) {
        return new IllegalStateException("player.db query failed", e);
    }
}
