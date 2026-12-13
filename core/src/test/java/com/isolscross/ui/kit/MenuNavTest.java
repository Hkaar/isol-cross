// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MenuNavTest {
    @Test
    void movesWrapBothWays() {
        var nav = new MenuNav();
        var all = new boolean[] {true, true, true};
        nav.select(2);
        assertTrue(nav.move(1, all));
        assertEquals(0, nav.selected());
        assertTrue(nav.move(-1, all));
        assertEquals(2, nav.selected());
    }

    @Test
    void skipsDisabledRows() {
        var nav = new MenuNav();
        var flags = new boolean[] {true, false, true};
        nav.select(0);
        nav.move(1, flags);
        assertEquals(2, nav.selected());
        nav.move(-1, flags);
        assertEquals(0, nav.selected());
    }

    @Test
    void fromNoneForwardPicksFirstAndBackwardPicksLastEnabled() {
        var flags = new boolean[] {false, true, true, false};
        var nav = new MenuNav();
        nav.move(1, flags);
        assertEquals(1, nav.selected());
        nav.clear();
        nav.move(-1, flags);
        assertEquals(2, nav.selected());
    }

    @Test
    void allDisabledChangesNothing() {
        var nav = new MenuNav();
        assertFalse(nav.move(1, new boolean[] {false, false}));
        assertEquals(-1, nav.selected());
    }

    @Test
    void syncClearsDisabledOrOutOfRangeSelection() {
        var nav = new MenuNav();
        nav.select(1);
        nav.sync(new boolean[] {true, false});
        assertEquals(-1, nav.selected());
        nav.select(2);
        nav.sync(new boolean[] {true, true});
        assertEquals(-1, nav.selected());
        nav.select(1);
        nav.sync(new boolean[] {true, true});
        assertEquals(1, nav.selected());
    }
}
