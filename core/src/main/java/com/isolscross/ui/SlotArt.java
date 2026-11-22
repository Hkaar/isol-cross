package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.isolscross.puzzle.ActionType;

/**
 * Procedural action-type art (spec §3.6): diagonal hatching for Attack, dots for Recover, waves for
 * Faith; sword, heart, and droplet icons. All drawing uses a ShapeRenderer in Filled mode.
 */
public final class SlotArt {
    private SlotArt() {}

    private static final float SPACING = 9f;
    private static final float STROKE = 1.6f;

    public static void pattern(ShapeRenderer s, ActionType type, float x, float y, float w, float h) {
        s.setColor(Palette.tintOf(type));
        s.rect(x, y, w, h);
        s.setColor(Palette.inkOf(type));
        switch (type) {
            case ATTACK -> hatch(s, x, y, w, h);
            case RECOVER -> dots(s, x, y, w, h);
            case MANA -> waves(s, x, y, w, h);
        }
    }

    private static void hatch(ShapeRenderer s, float x, float y, float w, float h) {
        for (float k = -h; k < w; k += SPACING) {
            float t0 = Math.max(0, -k);
            float t1 = Math.min(h, w - k);
            if (t1 > t0) s.rectLine(x + k + t0, y + t0, x + k + t1, y + t1, STROKE);
        }
    }

    private static void dots(ShapeRenderer s, float x, float y, float w, float h) {
        for (float dy = SPACING / 2; dy < h; dy += SPACING) {
            float shift = ((int) (dy / SPACING) % 2 == 0) ? 0 : SPACING / 2;
            for (float dx = SPACING / 2 + shift; dx < w; dx += SPACING) s.circle(x + dx, y + dy, 1.7f, 8);
        }
    }

    private static void waves(ShapeRenderer s, float x, float y, float w, float h) {
        float amp = 2.2f;
        for (float dy = SPACING / 2; dy + amp < h; dy += SPACING) {
            float px = x;
            float py = y + dy;
            for (float dx = 2; dx <= w; dx += 2) {
                float nx = x + dx;
                float ny = y + dy + amp * MathUtils.sin(dx / 12f * MathUtils.PI2);
                if (ny - y > amp && ny - y < h) s.rectLine(px, py, nx, ny, STROKE);
                px = nx;
                py = ny;
            }
        }
    }

    /** Draws the type's icon on a light disc centered at (cx, cy), {@code size} across. */
    public static void icon(ShapeRenderer s, ActionType type, float cx, float cy, float size) {
        s.setColor(Palette.CELL);
        s.circle(cx, cy, size * 0.62f, 20);
        s.setColor(Palette.of(type));
        float u = size;
        switch (type) {
            case ATTACK -> {
                s.rectLine(cx, cy - 0.12f * u, cx, cy + 0.38f * u, 0.14f * u);
                s.triangle(cx - 0.07f * u, cy + 0.38f * u, cx + 0.07f * u, cy + 0.38f * u, cx, cy + 0.5f * u);
                s.rectLine(cx - 0.22f * u, cy - 0.14f * u, cx + 0.22f * u, cy - 0.14f * u, 0.08f * u);
                s.rectLine(cx, cy - 0.14f * u, cx, cy - 0.38f * u, 0.08f * u);
                s.circle(cx, cy - 0.42f * u, 0.07f * u, 10);
            }
            case RECOVER -> {
                float r = 0.2f * u;
                s.circle(cx - r * 0.95f, cy + 0.1f * u, r, 16);
                s.circle(cx + r * 0.95f, cy + 0.1f * u, r, 16);
                s.triangle(cx - 2 * r * 0.98f, cy + 0.04f * u, cx + 2 * r * 0.98f, cy + 0.04f * u, cx, cy - 0.42f * u);
            }
            case MANA -> {
                float r = 0.26f * u;
                s.circle(cx, cy - 0.14f * u, r, 18);
                s.triangle(cx - r * 0.95f, cy - 0.06f * u, cx + r * 0.95f, cy - 0.06f * u, cx, cy + 0.46f * u);
            }
        }
    }
}
