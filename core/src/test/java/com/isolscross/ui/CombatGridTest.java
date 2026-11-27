package com.isolscross.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CombatGridTest {
    private static final int[][] SIZES = {{5, 5}, {6, 6}, {7, 7}, {8, 8}, {5, 6}, {6, 5}};

    @Test
    void cellsAreWholePixels() {
        for (var size : SIZES) {
            float cell = CombatScreen.cellSize(size[0], size[1]);
            assertEquals(Math.floor(cell), cell, size[0] + "x" + size[1]);
        }
    }

    @Test
    void gridFrameStaysClearOfTopBarAndActionButtons() {
        for (var size : SIZES) {
            int rows = size[0];
            int cols = size[1];
            float cell = CombatScreen.cellSize(rows, cols);
            float top = CombatScreen.gridTop(rows, cell);
            float left = CombatScreen.gridLeft(cols, cell);
            String id = rows + "x" + cols;
            assertTrue(top + 10 <= 660, id);
            assertTrue(top - rows * cell - 10 >= 66, id); // above the 4..64 button row
            assertTrue(left - 10 >= 22, id);
            assertTrue(left + cols * cell + 10 <= 32 + 560 + 10, id);
        }
    }
}
