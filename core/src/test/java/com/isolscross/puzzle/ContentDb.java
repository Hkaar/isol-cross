// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Builds in-memory content.db stores (spec §5.6) for tests; never touches the real database file. */
public final class ContentDb {
    private ContentDb() {}

    public static ContentStore store(Encounter... grids) {
        return store(List.of(grids), Map.of());
    }

    /** {@code clues} lists each answer's clues in descending {@code uses} order. */
    public static ContentStore store(List<Encounter> grids, Map<String, List<String>> clues) {
        try {
            var conn = DriverManager.getConnection("jdbc:sqlite::memory:");
            create(conn);
            for (var g : grids) insert(conn, g);
            for (var entry : clues.entrySet()) {
                var list = entry.getValue();
                for (int i = 0; i < list.size(); i++) insertClue(conn, entry.getKey(), list.get(i), list.size() - i);
            }
            return new ContentStore(conn);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Creates the empty tables and sets the schema version; callers fill them with {@link #insert}/{@link #insertClue}. */
    public static void create(Connection conn) throws SQLException {
        try (var st = conn.createStatement()) {
            st.execute("CREATE TABLE puzzles (id TEXT PRIMARY KEY, source TEXT NOT NULL, rows INTEGER NOT NULL,"
                    + " cols INTEGER NOT NULL, difficulty INTEGER NOT NULL CHECK (difficulty BETWEEN 1 AND 4),"
                    + " layout TEXT NOT NULL)");
            st.execute("CREATE TABLE words (puzzle_id TEXT NOT NULL REFERENCES puzzles(id),"
                    + " direction TEXT NOT NULL CHECK (direction IN ('across','down')), number INTEGER NOT NULL,"
                    + " row INTEGER NOT NULL, col INTEGER NOT NULL, answer TEXT NOT NULL, clue TEXT NOT NULL,"
                    + " PRIMARY KEY (puzzle_id, direction, number))");
            st.execute("CREATE TABLE clue_bank (id INTEGER PRIMARY KEY, answer TEXT NOT NULL, clue TEXT NOT NULL,"
                    + " source TEXT NOT NULL, uses INTEGER NOT NULL)");
            st.execute("CREATE INDEX puzzles_by_tier ON puzzles(difficulty, rows, cols)");
            st.execute("CREATE INDEX clue_bank_by_answer ON clue_bank(answer)");
            st.execute("PRAGMA user_version = " + ContentStore.SCHEMA_VERSION);
        }
    }

    public static void insert(Connection conn, Encounter e) throws SQLException {
        var layout = new StringBuilder();
        for (int r = 0; r < e.layout().length; r++) {
            if (r > 0) layout.append('\n');
            for (var cell : e.layout()[r]) layout.append(cell);
        }
        try (var ps = conn.prepareStatement(
                "INSERT INTO puzzles (id, source, rows, cols, difficulty, layout) VALUES (?, 'test', ?, ?, ?, ?)")) {
            ps.setString(1, e.puzzleId());
            ps.setInt(2, e.rows());
            ps.setInt(3, e.cols());
            ps.setInt(4, e.difficulty());
            ps.setString(5, layout.toString());
            ps.executeUpdate();
        }
        try (var ps = conn.prepareStatement(
                "INSERT INTO words (puzzle_id, direction, number, row, col, answer, clue) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            for (var direction : List.of("across", "down")) {
                for (var w : direction.equals("across") ? e.across() : e.down()) {
                    ps.setString(1, e.puzzleId());
                    ps.setString(2, direction);
                    ps.setInt(3, w.number());
                    ps.setInt(4, w.row());
                    ps.setInt(5, w.col());
                    ps.setString(6, w.answer());
                    ps.setString(7, w.clue());
                    ps.executeUpdate();
                }
            }
        }
    }

    public static void insertClue(Connection conn, String answer, String clue, int uses) throws SQLException {
        try (var ps = conn.prepareStatement(
                "INSERT INTO clue_bank (answer, clue, source, uses) VALUES (?, ?, 'test', ?)")) {
            ps.setString(1, answer);
            ps.setString(2, clue);
            ps.setInt(3, uses);
            ps.executeUpdate();
        }
    }
}
