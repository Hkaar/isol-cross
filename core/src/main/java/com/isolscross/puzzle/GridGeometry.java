// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import java.util.ArrayList;
import java.util.List;

/** Run finding and standard numbering; mirrors pipeline grid.py. "#" is a black cell. */
public final class GridGeometry {
    private GridGeometry() {}

    private static boolean black(String[][] layout, int r, int c) {
        return "#".equals(layout[r][c]);
    }

    /** Every maximal run of length >= 2: across runs then down runs, each row-major. */
    public static List<Run> findRuns(String[][] layout) {
        var runs = new ArrayList<Run>();
        int rows = layout.length;
        for (int r = 0; r < rows; r++) {
            int cols = layout[r].length;
            int c = 0;
            while (c < cols) {
                if (black(layout, r, c)) { c++; continue; }
                int start = c;
                while (c < cols && !black(layout, r, c)) c++;
                if (c - start >= 2) runs.add(new Run(Direction.ACROSS, r, start, c - start));
            }
        }
        var down = new ArrayList<Run>();
        int cols = rows == 0 ? 0 : layout[0].length;
        for (int c = 0; c < cols; c++) {
            int r = 0;
            while (r < rows) {
                if (black(layout, r, c)) { r++; continue; }
                int start = r;
                while (r < rows && !black(layout, r, c)) r++;
                if (r - start >= 2) down.add(new Run(Direction.DOWN, start, c, r - start));
            }
        }
        down.sort((a, b) -> a.row() != b.row() ? Integer.compare(a.row(), b.row()) : Integer.compare(a.col(), b.col()));
        runs.addAll(down);
        return runs;
    }

    /** Standard crossword numbering; 0 means unnumbered. */
    public static int[][] numberGrid(String[][] layout) {
        int rows = layout.length;
        int cols = rows == 0 ? 0 : layout[0].length;
        var nums = new int[rows][cols];
        int next = 1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (black(layout, r, c)) continue;
                boolean across = (c == 0 || black(layout, r, c - 1)) && c + 1 < cols && !black(layout, r, c + 1);
                boolean down = (r == 0 || black(layout, r - 1, c)) && r + 1 < rows && !black(layout, r + 1, c);
                if (across || down) nums[r][c] = next++;
            }
        }
        return nums;
    }
}
