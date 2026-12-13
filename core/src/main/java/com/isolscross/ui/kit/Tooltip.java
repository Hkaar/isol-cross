// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;

/** The hover tooltip: a panel with a title line and wrapped body near the pointer. */
public final class Tooltip implements Widget {
    private Ui.Tip tip;
    private float x, top, w, h;
    private com.badlogic.gdx.math.Vector2 pointer;

    public Tooltip set(Ui.Tip tip, com.badlogic.gdx.math.Vector2 pointer) {
        this.tip = tip;
        this.pointer = pointer;
        return this;
    }

    public static float tipWidth(float titleWidth, float bodyWidth) {
        return Math.max(Theme.TIP_MIN_W, Math.min(Theme.TIP_MAX_W, Math.max(titleWidth, bodyWidth) + 2 * Theme.PANEL_PAD));
    }

    public static float tipX(float mouseX, float w) {
        float x = mouseX + Theme.TIP_OFFSET + w > Theme.W ? mouseX - Theme.TIP_OFFSET - w : mouseX + Theme.TIP_OFFSET;
        return Math.max(Theme.TIP_EDGE, Math.min(Theme.W - w - Theme.TIP_EDGE, x));
    }

    /** The tooltip's top edge. */
    public static float tipTop(float mouseY, float h) {
        float t = mouseY + Theme.TIP_OFFSET + h > Theme.TIP_TOP_LIMIT ? mouseY - Theme.TIP_OFFSET
                : mouseY + Theme.TIP_OFFSET + h;
        return Math.max(h + Theme.TIP_EDGE, Math.min(Theme.TIP_TOP_LIMIT, t));
    }

    private void measure(Ui ui) {
        var body = ui.game.fonts.body;
        w = tipWidth(ui.textWidth(body, tip.title()), ui.textWidth(body, tip.body()));
        float bodyH = ui.wrappedHeight(body, tip.body(), w - 2 * Theme.PANEL_PAD);
        h = Theme.PANEL_PAD + ui.cap(body) + Theme.BLOCK_GAP + bodyH + Theme.PANEL_PAD;
        x = tipX(pointer.x, w);
        top = tipTop(pointer.y, h);
    }

    @Override
    public void shapes(Ui ui) {
        measure(ui);
        ui.chrome.panel(ui.game.shapes, x, top - h, w, h);
    }

    @Override
    public void text(Ui ui) {
        var body = ui.game.fonts.body;
        float inner = w - 2 * Theme.PANEL_PAD;
        ui.textFit(body, Palette.ACTIVE, tip.title(), x + Theme.PANEL_PAD, top - Theme.PANEL_PAD, inner, Align.left);
        ui.textWrapped(body, Palette.TEXT, tip.body(), x + Theme.PANEL_PAD,
                top - Theme.PANEL_PAD - ui.cap(body) - Theme.BLOCK_GAP, inner);
    }
}
