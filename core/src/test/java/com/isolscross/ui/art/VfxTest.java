// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VfxTest {
    @Test
    void frameAdvancesAtTenFpsAndHoldsTheLastFrame() {
        assertEquals(0, Vfx.HEAL.frame(0));
        assertEquals(3, Vfx.HEAL.frame(0.35f));
        assertEquals(Vfx.HEAL.frames() - 1, Vfx.HEAL.frame(99));
    }

    @Test
    void durationIsFramesOverFps() {
        assertEquals(1.2f, Vfx.HEAL.duration(), 1e-6f);
    }

    @Test
    void longerWordsGetBiggerSlashes() {
        assertEquals(Vfx.HOLY_SLASH_A, Vfx.slashFor(3));
        assertEquals(Vfx.HOLY_SLASH_B, Vfx.slashFor(4));
        assertEquals(Vfx.HOLY_SLASH_C, Vfx.slashFor(5));
        assertEquals(Vfx.HOLY_SLASH_C, Vfx.slashFor(7));
    }
}
