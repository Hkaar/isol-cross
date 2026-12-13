// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.sqlite.SQLiteConfig;

/** Read-only queries on content.db (spec §5.6): puzzles, their words and the clue bank. All content SQL lives here. */
public final class ContentStore implements AutoCloseable {
    public static final int SCHEMA_VERSION = 1;

    private final Connection connection;

    /** Opens {@code file} read-only. */
    public static ContentStore open(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException(
                    "Missing " + file + "; run the pipeline (cd pipeline && uv run python -m isols_pipeline)");
        }
        var config = new SQLiteConfig();
        config.setReadOnly(true);
        Connection conn;
        try {
            conn = config.createConnection("jdbc:sqlite:" + file);
        } catch (SQLException e) {
            throw new IllegalStateException("content.db query failed", e);
        }
        try {
            return new ContentStore(conn);
        } catch (RuntimeException e) {
            try {
                conn.close();
            } catch (SQLException suppressed) {
                e.addSuppressed(suppressed);
            }
            throw e;
        }
    }

    /** Takes ownership of {@code connection}; fails when its schema version is not {@link #SCHEMA_VERSION}. */
    public ContentStore(Connection connection) {
        this.connection = connection;
        try (var st = connection.createStatement(); var rs = st.executeQuery("PRAGMA user_version")) {
            int version = rs.next() ? rs.getInt(1) : 0;
            if (version != SCHEMA_VERSION) {
                throw new IllegalStateException("content.db schema version " + version + ", expected "
                        + SCHEMA_VERSION + "; regenerate it with the pipeline");
            }
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    public List<String> puzzleIds() {
        return strings("SELECT id FROM puzzles ORDER BY id");
    }

    /** Ids of puzzles in {@code difficulties} whose larger side is within [minSize, maxSize], sorted by id. */
    public List<String> puzzleIds(Set<Integer> difficulties, int minSize, int maxSize) {
        if (difficulties.isEmpty()) return List.of();
        // Only the placeholder count is built from the set size; every value is bound.
        var placeholders = String.join(", ", Collections.nCopies(difficulties.size(), "?"));
        var sql = "SELECT id FROM puzzles WHERE difficulty IN (" + placeholders
                + ") AND MAX(rows, cols) BETWEEN ? AND ? ORDER BY id";
        try (var ps = connection.prepareStatement(sql)) {
            int i = 1;
            for (int d : difficulties) ps.setInt(i++, d);
            ps.setInt(i++, minSize);
            ps.setInt(i, maxSize);
            return column(ps);
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    /** Loads a puzzle without validating it, so the slice viewer can show broken ones. */
    public Optional<Encounter> encounter(String puzzleId) {
        try (var ps = connection.prepareStatement(
                "SELECT rows, cols, difficulty, layout FROM puzzles WHERE id = ?")) {
            ps.setString(1, puzzleId);
            int rows, cols, difficulty;
            String layoutText;
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                rows = rs.getInt(1);
                cols = rs.getInt(2);
                difficulty = rs.getInt(3);
                layoutText = rs.getString(4);
            }
            var lines = layoutText.split("\n", -1);
            var layout = new String[lines.length][];
            for (int r = 0; r < lines.length; r++) layout[r] = lines[r].split("");

            var across = new ArrayList<ClueEntry>();
            var down = new ArrayList<ClueEntry>();
            try (var words = connection.prepareStatement(
                    "SELECT direction, number, row, col, answer, clue FROM words"
                            + " WHERE puzzle_id = ? ORDER BY direction, number")) {
                words.setString(1, puzzleId);
                try (var rs = words.executeQuery()) {
                    while (rs.next()) {
                        var entry = new ClueEntry(rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getString(5),
                                rs.getString(6));
                        ("across".equals(rs.getString(1)) ? across : down).add(entry);
                    }
                }
            }
            return Optional.of(new Encounter(puzzleId, rows, cols, difficulty, layout, List.copyOf(across),
                    List.copyOf(down)));
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    /** Clues for {@code answer}, best first: most used, then shortest, then alphabetical. */
    public List<String> clues(String answer) {
        try (var ps = connection.prepareStatement(
                "SELECT clue FROM clue_bank WHERE answer = ? ORDER BY uses DESC, LENGTH(clue), clue")) {
            ps.setString(1, answer);
            return column(ps);
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    private List<String> strings(String sql) {
        try (var ps = connection.prepareStatement(sql)) {
            return column(ps);
        } catch (SQLException e) {
            throw failed(e);
        }
    }

    private static List<String> column(PreparedStatement ps) throws SQLException {
        var out = new ArrayList<String>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(rs.getString(1));
        }
        return List.copyOf(out);
    }

    private static IllegalStateException failed(SQLException e) {
        return new IllegalStateException("content.db query failed", e);
    }
}
