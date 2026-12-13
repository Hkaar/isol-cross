// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

/**
 * Nine-patch frames. Drawn on a logical grid where one logical pixel is 2x2 image pixels, matching
 * the 2x scale of the sprites. Edges are uniform along their axis so stretching never smears; only
 * the corner squares carry ornaments.
 */
final class UiFrames {
    private UiFrames() {}

    private static final int OUT = 0xff0e0a12;
    private static final int GOLD_LO = 0xff6b5530;
    private static final int GOLD = 0xff9e8047;
    private static final int GOLD_HI = 0xffd2b468;
    private static final int GEM = 0xffb02a3c;
    private static final int FILL = 0xff292430;
    private static final int FILL_LO = 0xff1d1926;
    private static final int DARK = 0xff171420;
    private static final int CLEAR = 0;

    static final List<String> SLOTS = List.of("ui_grid_frame", "ui_slot");

    /** Nine-patch insets in image pixels, as written to assets/data/ui.json. */
    static final Map<String, Integer> INSETS = Map.of("ui_grid_frame", 10, "ui_slot", 4);

    private static int[] logicalSize(String slot) {
        return switch (slot) {
            case "ui_grid_frame" -> new int[] {20, 20};
            case "ui_slot" -> new int[] {10, 10};
            default -> throw new IllegalArgumentException("Unknown UI slot: " + slot);
        };
    }

    static BufferedImage render(String slot) {
        var size = logicalSize(slot);
        int w = size[0];
        int h = size[1];
        var img = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = pixel(slot, x, y, w, h);
                for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) img.setRGB(x * 2 + dx, y * 2 + dy, argb);
            }
        }
        return img;
    }

    private static boolean isCorner(int x, int y, int w, int h) {
        return (x == 0 || x == w - 1) && (y == 0 || y == h - 1);
    }

    private static boolean isStud(int x, int y, int w, int h) {
        return (x == 2 || x == w - 3) && (y == 2 || y == h - 3);
    }

    private static int pixel(String slot, int x, int y, int w, int h) {
        if (isCorner(x, y, w, h)) return CLEAR;
        int ring = Math.min(Math.min(x, y), Math.min(w - 1 - x, h - 1 - y));
        boolean hi = (y == ring && x < w - 1 - ring) || (x == ring && y < h - 1 - ring);
        return switch (slot) {
            case "ui_grid_frame" -> {
                if (isStud(x, y, w, h)) yield GEM;
                yield switch (ring) {
                    case 0, 3 -> OUT;
                    case 1 -> GOLD_LO;
                    case 2 -> hi ? GOLD_HI : GOLD;
                    case 4 -> FILL_LO;
                    default -> FILL;
                };
            }
            case "ui_slot" -> switch (ring) {
                case 0 -> OUT;
                case 1 -> GOLD_LO;
                default -> DARK;
            };
            default -> throw new IllegalArgumentException("Unknown UI slot: " + slot);
        };
    }
}
