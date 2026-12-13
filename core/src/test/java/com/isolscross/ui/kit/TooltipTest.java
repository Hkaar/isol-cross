// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TooltipTest {
    @Test
    void tipSitsRightOfCursorUnlessItWouldLeaveTheScreen() {
        assertEquals(118f, Tooltip.tipX(100, 340));
        assertEquals(1200 - 18 - 460f, Tooltip.tipX(1200, 460));
    }

    @Test
    void tipXClampsToScreen() {
        assertEquals(8f, Tooltip.tipX(10, 1270));
        assertTrue(Tooltip.tipX(1279, 460) + 460 <= 1280 - 8);
    }

    @Test
    void tipFlipsBelowCursorNearTopEdge() {
        assertEquals(300 + 18 + 100f, Tooltip.tipTop(300, 100));
        assertEquals(700 - 18f, Tooltip.tipTop(700, 100));
    }

    @Test
    void tipTopNeverLeavesRoomForLessThanItsHeight() {
        // Too tall to fit above or below the cursor: the top edge is pinned so the bottom stays on screen.
        assertEquals(708f, Tooltip.tipTop(100, 700));
    }

    @Test
    void tipWidthFitsContentBetweenMinAndMax() {
        assertEquals(220f, Tooltip.tipWidth(60, 80));
        assertEquals(332f, Tooltip.tipWidth(120, 300));
        assertEquals(460f, Tooltip.tipWidth(160, 600));
    }
}
