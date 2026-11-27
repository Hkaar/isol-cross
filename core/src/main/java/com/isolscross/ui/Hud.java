package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

final class Hud {
    private Hud() {}

    /** A framed bar: dark edge, back, fill with a highlight stripe on top and a shade stripe underneath. */
    static void bar(ShapeRenderer s, float x, float y, float w, float h, float fill, Color color) {
        s.setColor(Palette.EDGE_DARK);
        s.rect(x - 2, y - 2, w + 4, h + 4);
        s.setColor(Palette.BAR_BACK);
        s.rect(x, y, w, h);
        float fw = w * Math.max(0, Math.min(1, fill));
        if (fw > 0) stripes(s, x, y, fw, h, color);
    }

    /** One Faith pip, same recipe as {@link #bar}: empty is the back only. */
    static void segment(ShapeRenderer s, float x, float y, float w, float h, boolean filled, Color color) {
        s.setColor(Palette.BAR_BACK);
        s.rect(x, y, w, h);
        if (filled) stripes(s, x, y, w, h, color);
    }

    private static void stripes(ShapeRenderer s, float x, float y, float w, float h, Color color) {
        s.setColor(color);
        s.rect(x, y, w, h);
        s.setColor(color.r + (1 - color.r) * 0.35f, color.g + (1 - color.g) * 0.35f, color.b + (1 - color.b) * 0.35f, 1f);
        s.rect(x, y + h - Math.max(2, h / 6), w, Math.max(2, h / 6));
        s.setColor(color.r * 0.7f, color.g * 0.7f, color.b * 0.7f, 1f);
        s.rect(x, y, w, 2);
    }

    static void outline(ShapeRenderer s, float x, float y, float w, float h, float width, Color color) {
        s.setColor(color);
        s.rect(x, y, w, width);
        s.rect(x, y + h - width, w, width);
        s.rect(x, y, width, h);
        s.rect(x + w - width, y, width, h);
    }
}
