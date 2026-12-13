// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.isolscross.puzzle.ActionType;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.art.Sprites;

/**
 * Word-type art (spec §3.6) from tintable sprites: a tiled pattern per type (hatching, dots, waves) and a
 * glyph per type (sword, heart, droplet) on a badge. Patterns and glyphs are white masks tinted with the
 * active palette, so colorblind palettes recolor them while the shapes keep the meaning.
 */
final class SlotArt {
    private SlotArt() {}

    private static final int PATTERN_SCALE = 2;

    /** Fills a rect with the type's tint, then tiles the type's pattern over it. Batch pass. */
    static void pattern(SpriteBatch b, Sprites sprites, ActionType type, float x, float y, float w, float h) {
        b.setColor(Palette.tintOf(type));
        b.draw(sprites.pixel(), x, y, w, h);
        var tile = sprites.get(SpriteNames.pattern(type)).getTexture();
        b.setColor(Palette.inkOf(type));
        b.draw(tile, x, y, w, h, 0, 0, Math.round(w / PATTERN_SCALE), Math.round(h / PATTERN_SCALE), false, false);
        b.setColor(Color.WHITE);
    }

    /** Draws the type's badge and tinted glyph centered at (cx, cy), about {@code size} across. Batch pass. */
    static void icon(SpriteBatch b, Sprites sprites, ActionType type, float cx, float cy, float size) {
        int scale = Math.max(1, Math.round(size / 16f));
        float px = 16f * scale;
        float x = Math.round(cx - px / 2);
        float y = Math.round(cy - px / 2);
        b.draw(sprites.get(SpriteNames.TYPE_BADGE), x, y, px, px);
        b.setColor(Palette.of(type));
        b.draw(sprites.get(SpriteNames.type(type)), x, y, px, px);
        b.setColor(Color.WHITE);
    }
}
