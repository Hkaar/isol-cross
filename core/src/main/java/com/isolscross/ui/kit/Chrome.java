// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.isolscross.IsolsCross;
import com.isolscross.ui.Palette;
import com.isolscross.ui.UiSkin;
import java.util.ArrayList;
import java.util.List;

/**
 * Framed UI pieces (panels, buttons, slots, banners). Drawn in the shapes pass; a piece with skin art
 * is queued and drawn by {@link #flush} at the start of the next batch pass instead.
 */
public final class Chrome {
    private record Queued(String slot, float x, float y, float w, float h) {}

    public enum Look { NORMAL, HOVER, DISABLED }

    private final IsolsCross game;
    private final List<Queued> queue = new ArrayList<>();

    public Chrome(IsolsCross game) {
        this.game = game;
    }

    public void panel(ShapeRenderer s, float x, float y, float w, float h) {
        panel(s, x, y, w, h, Palette.FRAME);
    }

    public void panel(ShapeRenderer s, float x, float y, float w, float h, Color border) {
        if (game.skin.has(UiSkin.PANEL)) {
            queue.add(new Queued(UiSkin.PANEL, x, y, w, h));
            return;
        }
        framed(s, x, y, w, h, 4, border, Palette.PANEL);
        float c = 6;
        s.setColor(Palette.EDGE_LIGHT);
        s.rect(x + c, y + h - 4, w - 2 * c, 2);
        s.setColor(Palette.EDGE_DARK);
        s.rect(x + c, y + 2, w - 2 * c, 2);
    }

    public void button(ShapeRenderer s, Box b, Look look) {
        button(s, b.x(), b.y(), b.w(), b.h(), look);
    }

    public void button(ShapeRenderer s, Rectangle b, Look look) {
        button(s, b.x, b.y, b.width, b.height, look);
    }

    private void button(ShapeRenderer s, float x, float y, float w, float h, Look look) {
        var slot = switch (look) {
            case NORMAL -> UiSkin.BUTTON;
            case HOVER -> UiSkin.BUTTON_ACTIVE;
            case DISABLED -> UiSkin.BUTTON_DISABLED;
        };
        if (game.skin.has(slot)) {
            queue.add(new Queued(slot, x, y, w, h));
            return;
        }
        switch (look) {
            case NORMAL -> framed(s, x, y, w, h, 4, Palette.FRAME, Palette.PANEL);
            case HOVER -> framed(s, x, y, w, h, 4, Palette.ACTIVE, Palette.PANEL.cpy().lerp(Color.WHITE, 0.12f));
            case DISABLED -> framed(s, x, y, w, h, 4, Palette.BAR_BACK, Palette.BACKGROUND);
        }
    }

    public void slot(ShapeRenderer s, float x, float y, float size, boolean filled) {
        if (game.skin.has(UiSkin.SLOT)) {
            queue.add(new Queued(UiSkin.SLOT, x, y, size, size));
            return;
        }
        framed(s, x, y, size, size, 3, filled ? Palette.FRAME : Palette.BAR_BACK, Palette.BACKGROUND);
    }

    /** Undertale-style dialogue box: dark outer edge, thick light border, near-black fill. */
    public void dialogueBox(ShapeRenderer s, float x, float y, float w, float h) {
        s.setColor(Palette.EDGE_DARK);
        s.rect(x - 2, y - 2, w + 4, h + 4);
        s.setColor(Palette.TEXT);
        s.rect(x, y, w, h);
        s.setColor(Palette.DIALOGUE_FILL);
        s.rect(x + 4, y + 4, w - 8, h - 8);
    }

    /** Pixel Isol's cross cursor (14x14 px) centered at (cx, cy). */
    public void soulCursor(ShapeRenderer s, float cx, float cy, Color c) {
        float x = Math.round(cx);
        float y = Math.round(cy);
        s.setColor(Palette.EDGE_DARK);
        s.rect(x - 1, y - 8, 4, 14);
        s.rect(x - 6, y - 3, 14, 4);
        s.setColor(c);
        s.rect(x - 2, y - 7, 4, 14);
        s.rect(x - 7, y - 2, 14, 4);
        s.setColor(Palette.CRITICAL);
        s.rect(x - 1, y - 1, 2, 2);
    }

    public void banner(ShapeRenderer s, float cx, float cy, float w, float h) {
        if (game.skin.has(UiSkin.BANNER)) {
            queue.add(new Queued(UiSkin.BANNER, cx - w / 2, cy - h / 2, w, h));
            return;
        }
        s.setColor(Palette.PARCHMENT_SHADE);
        s.rect(cx - w / 2 - 14, cy - h / 2 - 6, 28, h);
        s.rect(cx + w / 2 - 14, cy - h / 2 - 6, 28, h);
        s.setColor(Palette.PARCHMENT);
        s.rect(cx - w / 2, cy - h / 2, w, h);
        s.setColor(Palette.PARCHMENT_SHADE);
        s.rect(cx - w / 2, cy + h / 2 - 2, w, 2);
        s.rect(cx - w / 2, cy - h / 2, w, 2);
    }

    public void parchment(ShapeRenderer s, float x, float y, float w, float h) {
        chamfered(s, x, y, w, h, 6, Palette.PARCHMENT_SHADE);
        chamfered(s, x + 4, y + 4, w - 8, h - 8, 6, Palette.PARCHMENT);
        s.setColor(Palette.PARCHMENT_SHADE.r, Palette.PARCHMENT_SHADE.g, Palette.PARCHMENT_SHADE.b, 0.5f);
        Hud.outline(s, x + 12, y + 12, w - 24, h - 24, 2, s.getColor());
    }

    /** Draws every queued skinned frame (batch must be open) and clears the queue. */
    public void flush(SpriteBatch b) {
        for (var q : queue) game.skin.draw(b, q.slot, q.x, q.y, q.w, q.h);
        queue.clear();
    }

    private void framed(ShapeRenderer s, float x, float y, float w, float h, float c, Color border, Color fill) {
        chamfered(s, x, y, w, h, c, border);
        chamfered(s, x + 2, y + 2, w - 4, h - 4, c, fill);
    }

    private static void chamfered(ShapeRenderer s, float x, float y, float w, float h, float c, Color color) {
        s.setColor(color);
        s.rect(x + c, y, w - 2 * c, h);
        s.rect(x, y + c, w, h - 2 * c);
    }
}
