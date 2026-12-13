// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Each effect sheet ships and matches the frame layout declared in {@link Vfx}. */
class ShippedVfxTest {
    @Test
    void sheetsMatchTheirFrameLayout() throws Exception {
        for (var vfx : Vfx.values()) {
            Path file = Path.of("..", "assets", "art", vfx.sheet() + ".png");
            assertTrue(Files.exists(file), "missing " + file);
            var img = ImageIO.read(file.toFile());
            assertEquals(vfx.frames() * vfx.frameW(), img.getWidth(), vfx + " width");
            assertEquals(vfx.frameH(), img.getHeight(), vfx + " height");
        }
    }
}
