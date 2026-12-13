// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import com.isolscross.ui.Audio;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** The generated files are committed, so regenerating must reproduce them bit for bit. */
class AssetGenTest {
    @Test
    void soundEffectsAreReproducible() {
        assertArrayEquals(Synth.sfx(Audio.Sfx.GOLD), Synth.sfx(Audio.Sfx.GOLD));
        assertArrayEquals(Synth.sfx(Audio.Sfx.BURN), Synth.sfx(Audio.Sfx.BURN));
    }

    @Test
    void musicIsReproducible() {
        assertArrayEquals(Synth.track(Audio.Track.COMBAT), Synth.track(Audio.Track.COMBAT));
    }

    @Test
    void backgroundsAreReproducible() {
        assertArrayEquals(pixels(Backgrounds.render("combat")), pixels(Backgrounds.render("combat")));
    }

    private static int[] pixels(BufferedImage img) {
        return img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
    }
}
