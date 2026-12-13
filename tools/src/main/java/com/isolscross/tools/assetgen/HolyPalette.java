// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * The game's art palette, taken from the VFX pack (cream, butter, peach, blush, dusty rose) and
 * extended with plum darks (with in-between steps), warm greys (with in-between steps) and muted
 * gold, HP red, Faith blue and Recover green so gameplay colours stay distinct. {@link #remap}
 * snaps any colour onto it: purples are turned toward rose first, everything is slightly
 * desaturated, then the nearest entry wins. {@link #snapAll} snaps a sprite's colours without
 * merging distinct shades, and {@link #dither} renders smooth shading as an ordered dither of two
 * palette entries.
 */
final class HolyPalette {
    private HolyPalette() {}

    static final int[] COLORS = {
        0xfdfdfd, 0xfef8d9, 0xfcf1b4, 0xefd1b8, 0xfcc6b4, 0xf1ae97, 0xd09180, // VFX pack
        0xa8665e, 0x7a4652, 0x523040, 0x33202e, 0x2b1b27, 0x22151f, 0x1a1018, // rose to plum
        0xd8c8bc, 0xc0b1aa, 0xa89a98, 0x908286, 0x786a74,                     // warm greys
        0xe8c070, 0xb88a4a, 0x7a5a34,                                         // gold, wood
        0xc84a56, 0x8e2a3e,                                                   // HP red
        0xdce4f8, 0xa8bcf0, 0x6e88d0, 0x3e4c8a,                               // Faith blue
        0xa8c49a, 0x6a8a6a,                                                   // Recover green
    };

    /** 4x4 Bayer matrix shared by the background gradient and {@link #dither}. */
    static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};

    private static final double MIX_PENALTY = 0.1;

    private record Mix(int a, int b, double t) {}

    private static final Map<Integer, Integer> CACHE = new HashMap<>();
    private static final Map<Integer, Mix> MIXES = new HashMap<>();

    /** Nearest palette colour (RGB, no alpha) for an RGB colour. */
    static synchronized int snap(int rgb) {
        return CACHE.computeIfAbsent(rgb & 0xffffff, HolyPalette::nearest);
    }

    private static int nearest(int rgb) {
        for (int c : COLORS) if (c == rgb) return rgb; // palette colours are fixed points
        int warm = warm(rgb);
        int best = COLORS[0];
        double bestD = Double.MAX_VALUE;
        for (int c : COLORS) {
            double d = distance(warm, c);
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    /** Turns purples toward rose and slightly desaturates, before matching against the palette. */
    private static int warm(int rgb) {
        float[] hsb = Color.RGBtoHSB(rgb >> 16 & 0xff, rgb >> 8 & 0xff, rgb & 0xff, null);
        float h = hsb[0];
        if (h > 0.68f && h < 0.9f && hsb[1] > 0.12f) h = 0.95f;
        return Color.HSBtoRGB(h, hsb[1] * 0.85f, hsb[2]) & 0xffffff;
    }

    /** "Redmean" weighted RGB distance: cheap and close to perceived difference. */
    private static double distance(int a, int b) {
        int ar = a >> 16 & 0xff, ag = a >> 8 & 0xff, ab = a & 0xff;
        int br = b >> 16 & 0xff, bg = b >> 8 & 0xff, bb = b & 0xff;
        double rm = (ar + br) / 2.0;
        int dr = ar - br, dg = ag - bg, db = ab - bb;
        return (2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db;
    }

    /**
     * Snaps one sprite's colours so distinct inputs stay distinct. Each colour takes its {@link #snap}
     * unless an input that snaps more closely already took it; then it takes the unused palette entry
     * nearest in CIELAB with lightness weighted 0.5, so a lighter or darker step of the same hue wins
     * over a hue jump. Palette colours map to themselves, so re-running is a no-op.
     */
    static Map<Integer, Integer> snapAll(Collection<Integer> rgbs) {
        var distinct = new ArrayList<>(new LinkedHashSet<>(rgbs));
        if (distinct.size() > COLORS.length) {
            throw new IllegalArgumentException(
                    distinct.size() + " colours exceed the " + COLORS.length + "-colour palette");
        }
        distinct.sort(Comparator.comparingDouble(HolyPalette::snapError));
        var out = new LinkedHashMap<Integer, Integer>();
        var used = new HashSet<Integer>();
        List<Integer> losers = new ArrayList<>();
        for (int rgb : distinct) {
            int c = snap(rgb);
            if (used.add(c)) out.put(rgb, c);
            else losers.add(rgb);
        }
        for (int rgb : losers) {
            double[] w = lab(warm(rgb));
            int best = -1;
            double bestD = Double.MAX_VALUE;
            for (int c : COLORS) {
                if (used.contains(c)) continue;
                double[] l = lab(c);
                double d = sq(0.5 * (w[0] - l[0])) + sq(w[1] - l[1]) + sq(w[2] - l[2]);
                if (d < bestD) {
                    bestD = d;
                    best = c;
                }
            }
            used.add(best);
            out.put(rgb, best);
        }
        return out;
    }

    private static double snapError(int rgb) {
        int c = snap(rgb);
        return c == rgb ? 0 : distance(warm(rgb), c);
    }

    private static double sq(double v) {
        return v * v;
    }

    /** sRGB (D65) to CIELAB. */
    private static double[] lab(int rgb) {
        double r = linear(rgb >> 16 & 0xff), g = linear(rgb >> 8 & 0xff), b = linear(rgb & 0xff);
        double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
        double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
        double fx = labF(x), fy = labF(y), fz = labF(z);
        return new double[] {116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double labF(double t) {
        return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116;
    }

    /**
     * Ordered-dither colour for pixel (x, y): mixes the colour's {@link #snap} with the one palette
     * entry that best completes it, choosing between them by the Bayer threshold.
     */
    static synchronized int dither(int rgb, int x, int y) {
        var m = MIXES.computeIfAbsent(rgb & 0xffffff, HolyPalette::mix);
        return m.t() > (BAYER[y & 3][x & 3] + 0.5) / 16 ? m.b() : m.a();
    }

    private static Mix mix(int rgb) {
        int a = snap(rgb);
        if (a == (rgb & 0xffffff)) return new Mix(a, a, 0);
        int w = warm(rgb);
        int ar = a >> 16 & 0xff, ag = a >> 8 & 0xff, ab = a & 0xff;
        int wr = (w >> 16 & 0xff) - ar, wg = (w >> 8 & 0xff) - ag, wb = (w & 0xff) - ab;
        Mix best = null;
        double bestErr = Double.MAX_VALUE;
        for (int c : COLORS) {
            int dr = (c >> 16 & 0xff) - ar, dg = (c >> 8 & 0xff) - ag, db = (c & 0xff) - ab;
            int dd = dr * dr + dg * dg + db * db;
            double t = dd == 0 ? 0 : Math.clamp((double) (wr * dr + wg * dg + wb * db) / dd, 0, 1);
            double err = sq(t * dr - wr) + sq(t * dg - wg) + sq(t * db - wb) + MIX_PENALTY * dd;
            if (err < bestErr) {
                bestErr = err;
                best = new Mix(a, c, t);
            }
        }
        return best;
    }

    /** A copy of {@code img} with every visible pixel snapped to the palette; alpha is kept. */
    static BufferedImage remap(BufferedImage img) {
        var out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int a = argb >>> 24;
                out.setRGB(x, y, a == 0 ? 0 : a << 24 | snap(argb));
            }
        }
        return out;
    }
}
