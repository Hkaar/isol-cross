// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpriteDataTest {
    private static final String VALID = """
            # two colors
            k=0e0a12
            w=f4ecd680

            .k.
            kwk
            """;

    @Test
    void parsesPaletteAndRows() {
        SpriteData d = SpriteData.parse(VALID);
        assertEquals(3, d.width());
        assertEquals(2, d.height());
        assertEquals(0, d.pixel(0, 0));
        assertEquals(0x0e0a12ff, d.pixel(1, 0));
        assertEquals(0xf4ecd680, d.pixel(1, 1));
        assertEquals(2, d.colorCount());
    }

    @Test
    void acceptsCrlf() {
        assertEquals(3, SpriteData.parse(VALID.replace("\n", "\r\n")).width());
    }

    @Test
    void raggedRowsAreRejected() {
        var e = assertThrows(IllegalArgumentException.class, () -> SpriteData.parse("k=000000\n\nkk\nk\n"));
        assertTrue(e.getMessage().contains("row 2"), e.getMessage());
    }

    @Test
    void unknownCharsAreRejected() {
        var e = assertThrows(IllegalArgumentException.class, () -> SpriteData.parse("k=000000\n\nkx\n"));
        assertTrue(e.getMessage().contains("'x'"), e.getMessage());
    }

    @Test
    void badPaletteEntriesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SpriteData.parse("k=00000\n\nk\n"));
        assertThrows(IllegalArgumentException.class, () -> SpriteData.parse("k:000000\n\nk\n"));
        assertThrows(IllegalArgumentException.class, () -> SpriteData.parse(".=000000\n\n.\n"));
        assertThrows(IllegalArgumentException.class, () -> SpriteData.parse("k=000000\nk=ffffff\n\nk\n"));
    }

    @Test
    void missingPartsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SpriteData.parse(""));
        assertThrows(IllegalArgumentException.class, () -> SpriteData.parse("k=000000\n\n"));
    }
}
