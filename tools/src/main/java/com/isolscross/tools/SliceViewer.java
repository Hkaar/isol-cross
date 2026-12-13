// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools;

import com.isolscross.Credits;
import com.isolscross.puzzle.ClueEntry;
import com.isolscross.puzzle.ContentStore;
import com.isolscross.puzzle.Encounter;
import com.isolscross.puzzle.EncounterValidator;
import com.isolscross.puzzle.ValidationIssue;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

/** Developer tool: browse puzzles from content.db, render grids and clues, flag validation failures (spec §5.4). */
public final class SliceViewer {
    private record Entry(String puzzleId, Encounter encounter, List<ValidationIssue> issues, String loadError) {
        String label() {
            if (loadError != null) return "ERROR  " + puzzleId;
            return issues.isEmpty() ? "OK  " + puzzleId : "FAIL(" + issues.size() + ")  " + puzzleId;
        }
    }

    private final JFrame frame = new JFrame("Isol's Cross \u2014 Slice Viewer");
    private final JLabel status = new JLabel();
    private final DefaultListModel<Entry> model = new DefaultListModel<>();
    private final JList<Entry> list = new JList<>(model);
    private final GridPanel grid = new GridPanel();
    private final JTextArea details = new JTextArea();
    private Path db;

    private SliceViewer(Path db) {
        this.db = db;
    }

    public static void main(String[] args) {
        System.out.println(Credits.CONSOLE_LINE);
        var db = args.length > 0 ? Path.of(args[0]) : Path.of("assets/data/content.db");
        SwingUtilities.invokeLater(() -> new SliceViewer(db).show());
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1100, 700);

        var open = new JButton("Open database\u2026");
        open.addActionListener(ev -> chooseDatabase());
        var top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(status);
        top.add(open);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(l, ((Entry) value).label(), index, selected, focus);
            }
        });
        list.addListSelectionListener(ev -> {
            if (!ev.getValueIsAdjusting()) showEntry(list.getSelectedValue());
        });
        var listScroll = new JScrollPane(list);
        listScroll.setPreferredSize(new java.awt.Dimension(300, 0));

        details.setEditable(false);
        details.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        var detailScroll = new JScrollPane(details);
        detailScroll.setPreferredSize(new java.awt.Dimension(400, 0));

        frame.add(top, BorderLayout.NORTH);
        frame.add(listScroll, BorderLayout.WEST);
        frame.add(new JScrollPane(grid), BorderLayout.CENTER);
        frame.add(detailScroll, BorderLayout.EAST);

        reload();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void chooseDatabase() {
        var chooser = new JFileChooser(db.toAbsolutePath().getParent() == null ? null : db.toAbsolutePath().getParent().toFile());
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            db = chooser.getSelectedFile().toPath();
            reload();
        }
    }

    private void reload() {
        model.clear();
        List<Entry> entries;
        try {
            entries = loadAll(db);
        } catch (RuntimeException ex) {
            status.setText(ex.getMessage());
            showEntry(null);
            return;
        }
        entries.forEach(model::addElement);
        if (entries.isEmpty()) {
            status.setText("No puzzles in " + db);
            showEntry(null);
            return;
        }
        long valid = entries.stream().filter(e -> e.loadError() == null && e.issues().isEmpty()).count();
        status.setText(db + " \u2014 " + valid + "/" + entries.size() + " valid");
        list.setSelectedIndex(0);
    }

    /** Every puzzle in {@code db}; a puzzle that fails to load becomes an error entry. Throws if the db can't be opened. */
    private static List<Entry> loadAll(Path db) {
        if (!Files.isRegularFile(db)) return List.of();
        var entries = new ArrayList<Entry>();
        try (var store = ContentStore.open(db)) {
            for (var id : store.puzzleIds()) {
                try {
                    var encounter = store.encounter(id).orElseThrow();
                    entries.add(new Entry(id, encounter, EncounterValidator.validate(encounter), null));
                } catch (RuntimeException ex) {
                    entries.add(new Entry(id, null, List.of(), ex.getClass().getSimpleName() + ": " + ex.getMessage()));
                }
            }
        }
        return entries;
    }

    private void showEntry(Entry entry) {
        if (entry == null) {
            grid.setEncounter(null, List.of());
            details.setText("");
            return;
        }
        if (entry.loadError() != null) {
            grid.setEncounter(null, List.of());
            details.setText(entry.loadError());
            details.setCaretPosition(0);
            return;
        }
        var e = entry.encounter();
        grid.setEncounter(e, entry.issues());
        var sb = new StringBuilder();
        sb.append("puzzle_id: ").append(e.puzzleId()).append('\n');
        sb.append("grid_size: [").append(e.rows()).append(", ").append(e.cols()).append("]\n");
        sb.append("difficulty: ").append(e.difficulty()).append("\n\n");
        appendClues(sb, "ACROSS", e.across());
        appendClues(sb, "DOWN", e.down());
        sb.append("ISSUES\n");
        if (entry.issues().isEmpty()) sb.append("none\n");
        for (var issue : entry.issues()) sb.append(issue.code()).append(": ").append(issue.message()).append('\n');
        details.setText(sb.toString());
        details.setCaretPosition(0);
    }

    private static void appendClues(StringBuilder sb, String title, List<ClueEntry> clues) {
        sb.append(title).append('\n');
        for (var c : clues) {
            sb.append(c.number()).append("  (").append(c.row()).append(',').append(c.col()).append(")  ")
                    .append(c.answer()).append("  \u2014 ").append(c.clue()).append('\n');
        }
        sb.append('\n');
    }
}
