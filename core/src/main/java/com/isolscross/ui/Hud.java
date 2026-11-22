package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

final class Hud {
    private Hud() {}

    static void bar(ShapeRenderer s, float x, float y, float w, float h, float fill, Color color) {
        s.setColor(Palette.BAR_BACK);
        s.rect(x, y, w, h);
        s.setColor(color);
        s.rect(x, y, w * Math.max(0, Math.min(1, fill)), h);
    }

    static void outline(ShapeRenderer s, float x, float y, float w, float h, float width, Color color) {
        s.setColor(color);
        s.rect(x, y, w, width);
        s.rect(x, y + h - width, w, width);
        s.rect(x, y, width, h);
        s.rect(x + w - width, y, width, h);
    }
}
