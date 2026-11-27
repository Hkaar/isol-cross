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
    private static final int FILL_HI = 0xff363046;
    private static final int FILL_LO = 0xff1d1926;
    private static final int DARK = 0xff171420;
    private static final int AMBER = 0xfff2bf33;
    private static final int PARCH = 0xffccb285;
    private static final int PARCH_SH = 0xff947a4d;
    private static final int CLEAR = 0;

    static final List<String> SLOTS = List.of(
            "ui_panel", "ui_button", "ui_button_disabled", "ui_button_active",
            "ui_bar_frame", "ui_grid_frame", "ui_banner", "ui_slot");

    /** Nine-patch insets in image pixels, as written to assets/data/ui.json. */
    static final Map<String, Integer> INSETS = Map.of(
            "ui_panel", 10,
            "ui_button", 8,
            "ui_button_disabled", 8,
            "ui_button_active", 8,
            "ui_bar_frame", 4,
            "ui_grid_frame", 10,
            "ui_banner", 8,
            "ui_slot", 4);

    private static int[] logicalSize(String slot) {
        return switch (slot) {
            case "ui_panel" -> new int[] {16, 16};
            case "ui_button", "ui_button_disabled", "ui_button_active" -> new int[] {12, 12};
            case "ui_bar_frame" -> new int[] {8, 8};
            case "ui_grid_frame" -> new int[] {20, 20};
            case "ui_banner" -> new int[] {16, 10};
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
            case "ui_panel" -> {
                if (isStud(x, y, w, h)) yield GEM;
                yield switch (ring) {
                    case 0, 3 -> OUT;
                    case 1 -> GOLD_LO;
                    case 2 -> hi ? GOLD_HI : GOLD;
                    case 4 -> hi ? FILL_HI : FILL_LO;
                    default -> FILL;
                };
            }
            case "ui_button" -> switch (ring) {
                case 0 -> OUT;
                case 1 -> hi ? GOLD_HI : GOLD_LO;
                case 2 -> hi ? FILL_HI : FILL_LO;
                default -> FILL;
            };
            case "ui_button_active" -> switch (ring) {
                case 0 -> OUT;
                case 1 -> AMBER;
                case 2 -> 0xff4a4160;
                default -> 0xff3d3652;
            };
            case "ui_button_disabled" -> switch (ring) {
                case 0 -> OUT;
                case 1 -> 0xff3d3748;
                case 2 -> 0xff2a2535;
                default -> DARK;
            };
            case "ui_bar_frame" -> switch (ring) {
                case 0 -> OUT;
                case 1 -> hi ? GOLD_HI : GOLD_LO;
                default -> CLEAR;
            };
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
            case "ui_banner" -> banner(x, y, w, ring);
            case "ui_slot" -> switch (ring) {
                case 0 -> OUT;
                case 1 -> GOLD_LO;
                default -> DARK;
            };
            default -> throw new IllegalArgumentException("Unknown UI slot: " + slot);
        };
    }

    /** Swallowtail ribbon: a notch cut into each end, bordered in the outline colour. */
    private static int banner(int x, int y, int w, int ring) {
        int edge = Math.min(x, w - 1 - x);
        boolean notchRow = y == 4 || y == 5;
        if (notchRow && edge <= 1) return CLEAR;
        if (notchRow && edge == 2) return OUT;
        if ((y == 3 || y == 6) && edge == 1) return OUT;
        return switch (ring) {
            case 0 -> OUT;
            case 1 -> PARCH_SH;
            default -> PARCH;
        };
    }
}
