package com.isolscross.tools.assetgen;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

/** Dark 320x180 pixel-art scenes, upscaled 4x to the 1280x720 screen. Text and panels are drawn over them. */
final class Backgrounds {
    private Backgrounds() {}

    static final List<String> SCREENS = List.of(
            "mainmenu", "map", "combat", "campfire", "chest", "shop", "inventory", "skillchoice", "runend");

    private static final int W = 320;
    private static final int H = 180;
    private static final int SCALE = 4;
    private static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};
    private static final int GRADIENT_STEPS = 12;

    private static final int TOP = 0x1a1622;
    private static final int BOTTOM = 0x0e0a12;

    /** Float RGB canvas, channel values 0..255. */
    private static final class Canvas {
        final float[] px = new float[W * H * 3];

        void set(int x, int y, int rgb) {
            if (x < 0 || y < 0 || x >= W || y >= H) return;
            int i = (y * W + x) * 3;
            px[i] = rgb >> 16 & 0xff;
            px[i + 1] = rgb >> 8 & 0xff;
            px[i + 2] = rgb & 0xff;
        }

        void rect(int x0, int y0, int w, int h, int rgb) {
            for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) set(x, y, rgb);
        }

        void blend(int x, int y, int rgb, float alpha) {
            if (x < 0 || y < 0 || x >= W || y >= H) return;
            int i = (y * W + x) * 3;
            px[i] += ((rgb >> 16 & 0xff) - px[i]) * alpha;
            px[i + 1] += ((rgb >> 8 & 0xff) - px[i + 1]) * alpha;
            px[i + 2] += ((rgb & 0xff) - px[i + 2]) * alpha;
        }

        /** Additive radial glow with falloff (1 - d/r)^2. */
        void glow(double cx, double cy, double radius, int rgb, double peak) {
            for (int y = Math.max(0, (int) (cy - radius)); y < Math.min(H, (int) (cy + radius) + 1); y++) {
                for (int x = Math.max(0, (int) (cx - radius)); x < Math.min(W, (int) (cx + radius) + 1); x++) {
                    double d = Math.hypot(x - cx, y - cy);
                    if (d >= radius) continue;
                    double a = peak * Math.pow(1 - d / radius, 2);
                    int i = (y * W + x) * 3;
                    px[i] = (float) Math.min(255, px[i] + (rgb >> 16 & 0xff) * a);
                    px[i + 1] = (float) Math.min(255, px[i + 1] + (rgb >> 8 & 0xff) * a);
                    px[i + 2] = (float) Math.min(255, px[i + 2] + (rgb & 0xff) * a);
                }
            }
        }

        void vignette(double edgeFactor) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    double dx = (x - W / 2.0) / (W / 2.0);
                    double dy = (y - H / 2.0) / (H / 2.0);
                    double d = Math.min(1, Math.sqrt((dx * dx + dy * dy) / 2));
                    double t = Math.max(0, (d - 0.35) / 0.65);
                    double f = 1 - (1 - edgeFactor) * t * t;
                    int i = (y * W + x) * 3;
                    px[i] *= (float) f;
                    px[i + 1] *= (float) f;
                    px[i + 2] *= (float) f;
                }
            }
        }

        void desaturate(double amount) {
            for (int i = 0; i < px.length; i += 3) {
                float grey = (px[i] + px[i + 1] + px[i + 2]) / 3;
                for (int c = 0; c < 3; c++) px[i + c] += (grey - px[i + c]) * (float) amount;
            }
        }
    }

    private static int lerp(int a, int b, double t) {
        int r = (int) Math.round((a >> 16 & 0xff) * (1 - t) + (b >> 16 & 0xff) * t);
        int g = (int) Math.round((a >> 8 & 0xff) * (1 - t) + (b >> 8 & 0xff) * t);
        int bl = (int) Math.round((a & 0xff) * (1 - t) + (b & 0xff) * t);
        return r << 16 | g << 8 | bl;
    }

    /** Vertical gradient quantised to a few steps with 4x4 ordered dithering between them. */
    private static void base(Canvas c) {
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double level = (double) y / (H - 1) * GRADIENT_STEPS;
                int step = (int) level;
                if (level - step > (BAYER[y & 3][x & 3] + 0.5) / 16) step++;
                c.set(x, y, lerp(TOP, BOTTOM, (double) step / GRADIENT_STEPS));
            }
        }
    }

    private static void arch(Canvas c, double cx, int baseY, double rx, double ry, int thickness, int rgb) {
        for (int y = (int) (baseY - ry); y <= baseY; y++) {
            for (int x = (int) (cx - rx - thickness); x <= cx + rx + thickness; x++) {
                double outer = Math.pow((x - cx) / (rx + thickness), 2) + Math.pow((y - baseY) / (ry + thickness), 2);
                double inner = Math.pow((x - cx) / rx, 2) + Math.pow((y - baseY) / ry, 2);
                if (outer <= 1 && inner >= 1) c.set(x, y, rgb);
            }
        }
    }

    static BufferedImage render(String screen) {
        var rng = new Random(screen.hashCode());
        var c = new Canvas();
        base(c);
        double vignette = 0.6;
        switch (screen) {
            case "mainmenu" -> mainMenu(c);
            case "map" -> map(c, rng);
            case "combat" -> combat(c, rng);
            case "campfire" -> campfire(c);
            case "chest" -> chest(c, rng);
            case "shop" -> shop(c);
            case "inventory" -> {
                for (int y = 0; y < H; y++) {
                    for (int x = 0; x < W; x++) {
                        double n = (rng.nextDouble() * 2 - 1) * 4;
                        c.blend(x, y, n > 0 ? 0xffffff : 0x000000, (float) Math.abs(n) / 255f);
                    }
                }
            }
            case "skillchoice" -> skillChoice(c);
            case "runend" -> {
                c.desaturate(0.5);
                c.rect(W / 2 - 6, 24, 12, 132, 0x2b2438);
                c.rect(W / 2 - 40, 58, 80, 12, 0x2b2438);
                vignette = 0.45;
            }
            default -> throw new IllegalArgumentException("Unknown screen: " + screen);
        }
        c.vignette(vignette);
        return upscale(c);
    }

    private static void mainMenu(Canvas c) {
        int[] columns = {16, 72, 160, 248, 304};
        for (int x : columns) c.rect(x - 7, 40, 14, 140, 0x15111c);
        for (int i = 0; i + 1 < columns.length; i++) {
            double mid = (columns[i] + columns[i + 1]) / 2.0;
            arch(c, mid, 40, (columns[i + 1] - columns[i]) / 2.0 - 7, 24, 4, 0x15111c);
        }
        for (int x = -160; x <= 480; x += 40) {
            for (int y = 120; y < H; y++) {
                double t = (y - 90) / 90.0;
                c.set((int) Math.round(160 + (x - 160) * t), y, 0x1c1724);
            }
        }
        c.glow(160, 60, 60, 0x6e4a90, 0.5);
    }

    private static void map(Canvas c, Random rng) {
        for (int sy = 0; sy < H; sy += 16) {
            for (int sx = 0; sx < W; sx += 16) {
                float tone = (rng.nextInt(7) - 3) / 255f;
                for (int y = sy; y < sy + 16; y++) {
                    for (int x = sx; x < sx + 16; x++) {
                        boolean edge = x % 16 == 0 || y % 16 == 0;
                        if (edge) c.set(x, y, 0x221b2b);
                        else c.blend(x, y, tone > 0 ? 0xffffff : 0x000000, Math.abs(tone) * 4);
                    }
                }
            }
        }
        for (int x = 0; x < W; x++) c.set(x, H / 2, 0x2b2438);
        for (int y = 0; y < H; y++) c.set(W / 2, y, 0x2b2438);
    }

    private static void combat(Canvas c, Random rng) {
        int floorTop = H - 30;
        for (int row = 0; row < floorTop / 4 + 1; row++) {
            int offset = (row % 2) * 4;
            for (int bx = -8; bx < W; bx += 8) {
                int tone = rng.nextBoolean() ? 0x1f1a27 : 0x262030;
                for (int y = row * 4; y < Math.min(row * 4 + 4, floorTop); y++) {
                    for (int x = bx + offset; x < bx + offset + 8; x++) {
                        boolean mortar = y == row * 4 || x == bx + offset;
                        c.set(x, y, mortar ? 0x181420 : tone);
                    }
                }
            }
        }
        c.rect(0, floorTop, W, 30, 0x17131e);
        c.rect(0, floorTop, W, 1, 0x2b2438);
        for (int x : new int[] {24, 296}) {
            c.rect(x - 1, 72, 3, 8, 0x3a2e22);
            c.glow(x, 70, 28, 0xb8862a, 0.35);
            c.rect(x - 1, 67, 3, 3, 0xf2d36b);
        }
    }

    private static void campfire(Canvas c) {
        for (int cx : new int[] {60, 160, 260}) {
            for (int y = 20; y < H; y++) {
                for (int x = cx - 26; x <= cx + 26; x++) {
                    double dx = (x - cx) / 26.0;
                    double top = 60 - 40 * Math.sqrt(Math.max(0, 1 - dx * dx));
                    if (y >= top) c.blend(x, y, 0x1e1828, 0.7f);
                }
            }
            arch(c, cx, 60, 26, 40, 3, 0x15111c);
        }
        c.glow(160, 130, 70, 0xd9701a, 0.3);
    }

    private static void chest(Canvas c, Random rng) {
        for (int row = 0; row * 16 < H; row++) {
            int offset = (row % 2) * 16;
            for (int sx = -32; sx < W; sx += 32) {
                float tone = (rng.nextInt(7) - 3) / 255f;
                for (int y = row * 16; y < row * 16 + 16; y++) {
                    for (int x = sx + offset; x < sx + offset + 32; x++) {
                        boolean edge = y == row * 16 || x == sx + offset;
                        if (edge) c.set(x, y, 0x1b1622);
                        else c.blend(x, y, tone > 0 ? 0xffffff : 0x000000, Math.abs(tone) * 4);
                    }
                }
            }
        }
        c.glow(160, 140, 60, 0xd2b468, 0.25);
    }

    private static void shop(Canvas c) {
        for (int y = 0; y < H; y++) {
            int plank = y / 10;
            int tone = plank % 2 == 0 ? 0x2b2018 : 0x33261c;
            for (int x = 0; x < W; x++) c.set(x, y, y % 10 == 0 ? 0x1a130e : tone);
        }
        for (int y : new int[] {50, 90, 130}) {
            c.rect(0, y, W, 2, 0x1a130e);
            c.rect(0, y - 1, W, 1, 0x4a3826);
        }
        for (int x : new int[] {60, 260}) {
            c.rect(x - 1, 24, 3, 3, 0xf2d36b);
            c.glow(x, 30, 24, 0xf2d36b, 0.3);
        }
    }

    private static void skillChoice(Canvas c) {
        c.glow(160, 90, 80, 0x4a6cc0, 0.25);
        for (int k = 0; k < 6; k++) {
            double angle = Math.toRadians(k * 60 + 15);
            for (int d = 4; d < 150; d++) {
                int x = (int) Math.round(160 + Math.cos(angle) * d);
                int y = (int) Math.round(90 + Math.sin(angle) * d);
                c.blend(x, y, 0x4a6cc0, (float) (0.12 * (1 - d / 150.0)));
            }
        }
    }

    private static BufferedImage upscale(Canvas c) {
        var img = new BufferedImage(W * SCALE, H * SCALE, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = (y * W + x) * 3;
                int rgb = clamp(c.px[i]) << 16 | clamp(c.px[i + 1]) << 8 | clamp(c.px[i + 2]);
                for (int dy = 0; dy < SCALE; dy++) for (int dx = 0; dx < SCALE; dx++) {
                    img.setRGB(x * SCALE + dx, y * SCALE + dy, rgb);
                }
            }
        }
        return img;
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }
}
