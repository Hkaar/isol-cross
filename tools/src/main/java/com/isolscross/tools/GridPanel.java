// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools;

import com.isolscross.puzzle.Encounter;
import com.isolscross.puzzle.GridGeometry;
import com.isolscross.puzzle.ValidationIssue;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.HashSet;
import java.util.List;
import javax.swing.JPanel;

final class GridPanel extends JPanel {
    private static final int CELL = 48;
    private static final int MARGIN = 16;

    private Encounter encounter;
    private List<ValidationIssue> issues = List.of();

    GridPanel() {
        setBackground(Color.LIGHT_GRAY);
    }

    void setEncounter(Encounter encounter, List<ValidationIssue> issues) {
        this.encounter = encounter;
        this.issues = issues == null ? List.of() : issues;
        if (encounter != null) {
            setPreferredSize(new Dimension(encounter.cols() * CELL + 2 * MARGIN, encounter.rows() * CELL + 2 * MARGIN));
        }
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (encounter == null) return;
        var g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        var layout = encounter.layout();
        var numbers = GridGeometry.numberGrid(layout);
        var letterFont = new Font(Font.SANS_SERIF, Font.BOLD, 22);
        var numberFont = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
        var markFont = new Font(Font.SANS_SERIF, Font.BOLD, 14);

        for (int r = 0; r < layout.length; r++) {
            for (int c = 0; c < layout[r].length; c++) {
                int x = MARGIN + c * CELL;
                int y = MARGIN + r * CELL;
                var cell = layout[r][c];
                if ("#".equals(cell)) {
                    g.setColor(Color.BLACK);
                    g.fillRect(x, y, CELL, CELL);
                    continue;
                }
                g.setColor(Color.WHITE);
                g.fillRect(x, y, CELL, CELL);
                g.setColor(Color.DARK_GRAY);
                g.drawRect(x, y, CELL, CELL);
                g.setColor(Color.BLACK);
                g.setFont(letterFont);
                var fm = g.getFontMetrics();
                g.drawString(cell, x + (CELL - fm.stringWidth(cell)) / 2, y + (CELL + fm.getAscent() - fm.getDescent()) / 2);
                int n = r < numbers.length && c < numbers[r].length ? numbers[r][c] : 0;
                if (n > 0) {
                    g.setFont(numberFont);
                    g.drawString(Integer.toString(n), x + 3, y + 11);
                }
            }
        }

        var flagged = new HashSet<Long>();
        for (var issue : issues) {
            if (issue.row() < 0 || issue.col() < 0) continue;
            if (!flagged.add(((long) issue.row() << 32) | issue.col())) continue;
            int x = MARGIN + issue.col() * CELL;
            int y = MARGIN + issue.row() * CELL;
            g.setColor(Color.RED);
            g.setStroke(new BasicStroke(3f));
            g.drawRect(x + 1, y + 1, CELL - 2, CELL - 2);
            g.setFont(markFont);
            var fm = g.getFontMetrics();
            g.drawString("!", x + CELL - fm.stringWidth("!") - 5, y + CELL - 5);
        }
        g.dispose();
    }
}
