package com.isolscross.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChromeTest {
    @Test
    void tipSitsRightOfCursorUnlessItWouldLeaveTheScreen() {
        assertEquals(118f, Chrome.tipX(100, 340));
        assertEquals(1200 - 18 - 340f, Chrome.tipX(1200, 340));
    }

    @Test
    void tipXClampsToScreen() {
        assertEquals(8f, Chrome.tipX(10, 1270));
        assertTrue(Chrome.tipX(1279, 340) + 340 <= 1280 - 8);
    }

    @Test
    void tipFlipsBelowCursorNearTopEdge() {
        assertEquals(300 + 18 + 100f, Chrome.tipTop(300, 100));
        assertEquals(700 - 18f, Chrome.tipTop(700, 100));
    }

    @Test
    void tipTopNeverLeavesRoomForLessThanItsHeight() {
        // Too tall to fit above or below the cursor: the top edge is pinned so the bottom stays on screen.
        assertEquals(708f, Chrome.tipTop(100, 700));
    }

    @Test
    void tipWidthFitsContentBetweenMinAndMax() {
        assertEquals(180f, Chrome.tipWidth(60, 80, 12));
        assertEquals(244f, Chrome.tipWidth(120, 220, 12));
        assertEquals(340f, Chrome.tipWidth(160, 500, 12));
    }
}
