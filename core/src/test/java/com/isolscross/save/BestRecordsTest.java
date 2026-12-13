// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BestRecordsTest {
    @Test
    void updateKeepsTheMaximumAndFlagsNewBests() {
        var first = BestRecords.NONE.update(1, 120);
        assertEquals(new BestRecords(1, 120), first.records());
        assertTrue(first.newDepth());
        assertTrue(first.newScore());

        var deeperLower = first.records().update(3, 90);
        assertEquals(new BestRecords(3, 120), deeperLower.records());
        assertTrue(deeperLower.newDepth());
        assertFalse(deeperLower.newScore());

        var tie = deeperLower.records().update(3, 120);
        assertEquals(new BestRecords(3, 120), tie.records());
        assertFalse(tie.newDepth());
        assertFalse(tie.newScore());

        var higher = tie.records().update(2, 400);
        assertEquals(new BestRecords(3, 400), higher.records());
        assertFalse(higher.newDepth());
        assertTrue(higher.newScore());
    }
}
