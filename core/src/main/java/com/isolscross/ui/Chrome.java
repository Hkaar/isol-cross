package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.isolscross.IsolsCross;
import java.util.ArrayList;
import java.util.List;

/**
 * Framed UI pieces (panels, buttons, slots, banners). Drawn in the shapes pass; a piece with skin art
 * is queued and drawn by {@link #flush} at the start of the next batch pass instead.
 */
final class Chrome {
    private record Queued(String slot, float x, float y, float w, float h) {}

    enum Look { NORMAL, HOVER, DISABLED }

    private final IsolsCross game;
    private final List<Queued> queue = new ArrayList<>();

    Chrome(IsolsCross game) {
        this.game = game;
    }

    void panel(ShapeRenderer s, float x, float y, float w, float h) {
        panel(s, x, y, w, h, Palette.FRAME);
    }

    void panel(ShapeRenderer s, float x, float y, float w, float h, Color border) {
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

    void button(ShapeRenderer s, Rectangle b, Look look) {
        var slot = switch (look) {
            case NORMAL -> UiSkin.BUTTON;
            case HOVER -> UiSkin.BUTTON_ACTIVE;
            case DISABLED -> UiSkin.BUTTON_DISABLED;
        };
        if (game.skin.has(slot)) {
            queue.add(new Queued(slot, b.x, b.y, b.width, b.height));
            return;
        }
        switch (look) {
            case NORMAL -> framed(s, b.x, b.y, b.width, b.height, 4, Palette.FRAME, Palette.PANEL);
            case HOVER -> framed(s, b.x, b.y, b.width, b.height, 4, Palette.ACTIVE, Palette.PANEL.cpy().lerp(Color.WHITE, 0.12f));
            case DISABLED -> framed(s, b.x, b.y, b.width, b.height, 4, Palette.BAR_BACK, Palette.BACKGROUND);
        }
    }

    /** Framed primary action button (Proceed/Leave/Back) with distinct hover and disabled states. */
    void primaryButton(ShapeRenderer s, Rectangle b, Look look) {
        button(s, b, look);
    }

    void slot(ShapeRenderer s, float x, float y, float size, boolean filled) {
        if (game.skin.has(UiSkin.SLOT)) {
            queue.add(new Queued(UiSkin.SLOT, x, y, size, size));
            return;
        }
        framed(s, x, y, size, size, 3, filled ? Palette.FRAME : Palette.BAR_BACK, Palette.BACKGROUND);
    }

    /** Faint pixel-rounded outline for an empty top-bar slot (potion or equipment). */
    void slotOutline(ShapeRenderer s, float x, float y, float size) {
        s.setColor(Palette.SLOT_OUTLINE);
        s.rect(x + 3, y + size - 2, size - 6, 2);
        s.rect(x + 3, y, size - 6, 2);
        s.rect(x, y + 3, 2, size - 6);
        s.rect(x + size - 2, y + 3, 2, size - 6);
        s.rect(x + 1, y + 1, 2, 2);
        s.rect(x + size - 3, y + 1, 2, 2);
        s.rect(x + 1, y + size - 3, 2, 2);
        s.rect(x + size - 3, y + size - 3, 2, 2);
    }

    /** Undertale-style dialogue box: dark outer edge, thick light border, near-black fill. */
    void dialogueBox(ShapeRenderer s, float x, float y, float w, float h) {
        s.setColor(Palette.EDGE_DARK);
        s.rect(x - 2, y - 2, w + 4, h + 4);
        s.setColor(Palette.TEXT);
        s.rect(x, y, w, h);
        s.setColor(Palette.DIALOGUE_FILL);
        s.rect(x + 4, y + 4, w - 8, h - 8);
    }

    /** Pixel Isol's cross cursor (14x14 px) centered at (cx, cy). */
    void soulCursor(ShapeRenderer s, float cx, float cy, Color c) {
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

    void banner(ShapeRenderer s, float cx, float cy, float w, float h) {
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

    void parchment(ShapeRenderer s, float x, float y, float w, float h) {
        chamfered(s, x, y, w, h, 6, Palette.PARCHMENT_SHADE);
        chamfered(s, x + 4, y + 4, w - 8, h - 8, 6, Palette.PARCHMENT);
        s.setColor(Palette.PARCHMENT_SHADE.r, Palette.PARCHMENT_SHADE.g, Palette.PARCHMENT_SHADE.b, 0.5f);
        Hud.outline(s, x + 12, y + 12, w - 24, h - 24, 2, s.getColor());
    }

    /** Draws every queued skinned frame (batch must be open) and clears the queue. */
    void flush(SpriteBatch b) {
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

    static float tipWidth(float titleWidth, float bodyWidth, float pad) {
        return Math.max(180, Math.min(340, Math.max(titleWidth, bodyWidth) + 2 * pad));
    }

    static float tipX(float mouseX, float w) {
        float x = mouseX + 18 + w > 1280 ? mouseX - 18 - w : mouseX + 18;
        return Math.max(8, Math.min(1280 - w - 8, x));
    }

    /** The tooltip's top edge. */
    static float tipTop(float mouseY, float h) {
        float top = mouseY + 18 + h > 712 ? mouseY - 18 : mouseY + 18 + h;
        return Math.max(h + 8, Math.min(712, top));
    }
}
