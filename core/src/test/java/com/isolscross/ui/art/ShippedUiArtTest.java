// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.isolscross.ui.UiSkin;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The shipped nine-patch frames and backgrounds meet the draw-order contracts of the screens. */
class ShippedUiArtTest {
    private static final Path ART = Path.of("..", "assets", "art");
    private static final List<String> SLOTS = List.of(
            UiSkin.PANEL, UiSkin.BUTTON, UiSkin.BUTTON_DISABLED, UiSkin.BUTTON_ACTIVE,
            UiSkin.BAR_FRAME, UiSkin.GRID_FRAME, UiSkin.BANNER, UiSkin.SLOT);
    private static final List<String> SCREENS = List.of(
            "mainmenu", "map", "combat", "campfire", "chest", "shop", "inventory", "skillchoice", "runend");

    private static BufferedImage load(String name) throws Exception {
        Path file = ART.resolve(name + ".png");
        assertTrue(Files.exists(file), "missing " + file);
        return ImageIO.read(file.toFile());
    }

    private static int center(BufferedImage img) {
        return img.getRGB(img.getWidth() / 2, img.getHeight() / 2);
    }

    @Test
    void framesFitTheirNinePatchInsets() throws Exception {
        var insets = new JsonReader()
                .parse(Files.readString(Path.of("..", "assets", "data", "ui.json")))
                .get("nine_patch_insets");
        for (String slot : SLOTS) {
            var img = load(slot);
            var e = insets.get(slot);
            int[] i = e.isArray()
                    ? new int[] {e.getInt(0), e.getInt(1), e.getInt(2), e.getInt(3)}
                    : new int[] {e.asInt(), e.asInt(), e.asInt(), e.asInt()};
            assertTrue(img.getWidth() >= i[0] + i[1] + 1, slot + " width " + img.getWidth());
            assertTrue(img.getHeight() >= i[2] + i[3] + 1, slot + " height " + img.getHeight());
        }
    }

    @Test
    void barFrameLeavesTheBarVisibleUnderIt() throws Exception {
        assertEquals(0, center(load(UiSkin.BAR_FRAME)) >>> 24);
    }

    @Test
    void gridFrameCentreIsTheOpaqueBlackCellColour() throws Exception {
        // Black cells aren't drawn over the frame; without it they're filled with Palette.PANEL.
        assertEquals(com.badlogic.gdx.graphics.Color.argb8888(com.isolscross.ui.Palette.PANEL),
                center(load(UiSkin.GRID_FRAME)));
    }

    @Test
    void panelsBannerAndSlotsAreOpaqueInside() throws Exception {
        for (String slot : List.of(UiSkin.PANEL, UiSkin.BANNER, UiSkin.SLOT)) {
            assertEquals(255, center(load(slot)) >>> 24, slot);
        }
    }

    @Test
    void buttonsAreNearlyOpaqueInside() throws Exception {
        for (String slot : List.of(UiSkin.BUTTON, UiSkin.BUTTON_DISABLED, UiSkin.BUTTON_ACTIVE)) {
            assertTrue((center(load(slot)) >>> 24) >= 220, slot);
        }
    }

    @Test
    void topBarFramesAndArrowShipAtTheirSize() throws Exception {
        for (String name : List.of("ui_frame_empty", "ui_frame_weapon", "ui_frame_armor", "ui_frame_accessory")) {
            var img = load(name);
            assertEquals(32, img.getWidth(), name);
            assertEquals(32, img.getHeight(), name);
        }
        var arrow = load("ui_arrow_down");
        assertEquals(14, arrow.getWidth());
        assertEquals(21, arrow.getHeight());
    }

    @Test
    void backgroundsAreFullScreenAndDarkEnoughForText() throws Exception {
        for (String screen : SCREENS) {
            var img = load("bg_" + screen);
            assertEquals(1280, img.getWidth(), screen);
            assertEquals(720, img.getHeight(), screen);
            double sum = 0;
            int bright = 0;
            int n = img.getWidth() * img.getHeight();
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int rgb = img.getRGB(x, y);
                    double lum = (0.2126 * (rgb >> 16 & 0xff) + 0.7152 * (rgb >> 8 & 0xff) + 0.0722 * (rgb & 0xff)) / 255;
                    sum += lum;
                    if (lum > 0.45) bright++;
                }
            }
            assertTrue(sum / n <= 0.25, screen + " mean luminance " + sum / n);
            assertTrue(bright <= n * 0.01, screen + " has " + bright + " bright pixels");
        }
    }
}
