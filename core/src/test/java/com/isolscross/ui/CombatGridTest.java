// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CombatGridTest {
    private static final int[][] SIZES = {{5, 5}, {6, 6}, {7, 7}, {8, 8}, {5, 6}, {6, 5}};
    /** Log panel content (cap + 2 lines) and the tallest guided-fight prompt. */
    private static final float[] LOWER_CONTENT = {60, 150};

    @Test
    void cellsAreWholePixels() {
        for (float lower : LOWER_CONTENT) {
            var area = CombatScreen.gridArea(lower);
            for (var size : SIZES) {
                float cell = CombatScreen.cellSize(area, size[0], size[1]);
                assertEquals(Math.floor(cell), cell, size[0] + "x" + size[1]);
            }
        }
    }

    @Test
    void gridFrameStaysInsideTheLeftColumnAndStaysLegible() {
        for (float lower : LOWER_CONTENT) {
            var area = CombatScreen.gridArea(lower);
            for (var size : SIZES) {
                int rows = size[0];
                int cols = size[1];
                float cell = CombatScreen.cellSize(area, rows, cols);
                float top = CombatScreen.gridTop(area, rows, cell);
                float left = CombatScreen.gridLeft(area, cols, cell);
                String id = rows + "x" + cols + " lower " + lower;
                assertTrue(top + 10 <= 652, id);
                assertTrue(top - rows * cell - 10 >= area.y(), id);
                assertTrue(left - 10 >= 24, id);
                assertTrue(left + cols * cell + 10 <= 600, id);
                assertTrue(cell >= 40, id);
            }
        }
    }
}
