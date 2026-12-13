// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FitTest {
    @Test
    void picksTheFirstWidthThatFits() {
        float[] widths = {552, 368, 184};
        assertEquals(1, Fit.firstFitting(widths, 400));
        assertEquals(0, Fit.firstFitting(widths, 600));
    }

    @Test
    void fallsBackToTheLastWhenNothingFits() {
        assertEquals(2, Fit.firstFitting(new float[] {552, 368, 184}, 100));
    }

    @Test
    void exactWidthFits() {
        assertEquals(0, Fit.firstFitting(new float[] {400}, 400));
    }
}
