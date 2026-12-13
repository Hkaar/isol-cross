// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EffectsTest {
    @Test
    void effectEndsWhenItsLastFrameHasPlayed() {
        var fx = new Effects();
        fx.play(Vfx.HEAL, 0, 0, 1);
        fx.update(Vfx.HEAL.duration() - 0.01f);
        assertEquals(1, fx.active());
        fx.update(0.02f);
        assertEquals(0, fx.active());
    }

    @Test
    void effectsAgeIndependently() {
        var fx = new Effects();
        fx.play(Vfx.HOLY_SLASH_B, 0, 0, 1);
        fx.update(0.3f);
        fx.play(Vfx.HEAL, 0, 0, 1);
        fx.update(0.2f);
        assertEquals(1, fx.active());
    }
}
