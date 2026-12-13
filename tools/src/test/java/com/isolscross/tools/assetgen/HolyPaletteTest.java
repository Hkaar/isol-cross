// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Re-running the importer must not drift already-converted .sprite palettes. */
class HolyPaletteTest {
    @Test
    void paletteColoursSnapToThemselves() {
        for (int c : HolyPalette.COLORS) assertEquals(c, HolyPalette.snap(c), Integer.toHexString(c));
    }

    @Test
    void snappingTwiceEqualsSnappingOnce() {
        for (int rgb = 0; rgb <= 0xffffff; rgb += 0x0f0b07) {
            int once = HolyPalette.snap(rgb);
            assertEquals(once, HolyPalette.snap(once), Integer.toHexString(rgb));
        }
    }

    private static final Set<Integer> PALETTE = new HashSet<>(Arrays.stream(HolyPalette.COLORS).boxed().toList());

    @Test
    void snapAllKeepsDistinctShadesDistinct() {
        var pilgrim = List.of(
                0x0e0a12, 0x82583a, 0x6a4630, 0xa97a52, 0xf2d36b, 0xb8862a, 0xd8641c, 0xfbe9a0,
                0x8a7f9c, 0xc9c0d8, 0x5e5473, 0xd6caa6, 0x3a2450, 0xf4ecd6, 0xa8997a);
        var mapped = HolyPalette.snapAll(pilgrim);
        assertEquals(15, new HashSet<>(mapped.values()).size());
        assertTrue(PALETTE.containsAll(mapped.values()));
    }

    @Test
    void snapAllMapsPaletteColoursToThemselves() {
        var mapped = HolyPalette.snapAll(List.of(0x1a1018, 0xfef8d9, 0x1a1018, 0xc84a56));
        mapped.forEach((in, out) -> assertEquals(in, out, Integer.toHexString(in)));
    }

    @Test
    void ditherKeepsPaletteColoursSolid() {
        for (int c : HolyPalette.COLORS) {
            for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
                assertEquals(c, HolyPalette.dither(c, x, y), Integer.toHexString(c));
            }
        }
    }

    @Test
    void ditherMixesTwoPaletteColoursForAnInBetweenShade() {
        var seen = new HashSet<Integer>();
        for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) seen.add(HolyPalette.dither(0x261823, x, y));
        assertTrue(seen.size() >= 2, seen.toString());
        assertTrue(PALETTE.containsAll(seen));
    }
}
