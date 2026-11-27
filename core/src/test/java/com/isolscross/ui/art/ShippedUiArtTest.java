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
            int inset = insets.getInt(slot);
            assertTrue(img.getWidth() >= 2 * inset + 2, slot + " width " + img.getWidth());
            assertTrue(img.getHeight() >= 2 * inset + 2, slot + " height " + img.getHeight());
        }
    }

    @Test
    void barFrameLeavesTheBarVisibleUnderIt() throws Exception {
        assertEquals(0, center(load(UiSkin.BAR_FRAME)) >>> 24);
    }

    @Test
    void gridFrameCentreIsTheOpaqueBlackCellColour() throws Exception {
        assertEquals(0xff292430, center(load(UiSkin.GRID_FRAME)));
    }

    @Test
    void panelsButtonsSlotsAndBannerAreOpaqueInside() throws Exception {
        for (String slot : List.of(
                UiSkin.PANEL, UiSkin.BUTTON, UiSkin.BUTTON_DISABLED, UiSkin.BUTTON_ACTIVE, UiSkin.BANNER, UiSkin.SLOT)) {
            assertEquals(255, center(load(slot)) >>> 24, slot);
        }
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
