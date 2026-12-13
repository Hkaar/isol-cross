// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.Color;
import com.isolscross.ui.Palette;

/** A framed block with consistent inner padding and an optional title row. */
public final class Panel implements Widget {
    private final Box box;
    private Color border = Palette.FRAME;
    private String title;

    public Panel(Box box) { this.box = box; }

    public Panel border(Color c) { border = c; return this; }

    public Panel title(String t) { title = t; return this; }

    public Box box() { return box; }

    public Box content(Ui ui) {
        var c = box.inset(Theme.PANEL_PAD);
        return title == null ? c : c.dropTop(ui.cap(ui.game.fonts.body) + Theme.PANEL_TITLE_GAP);
    }

    /** Outer height of a panel whose content is {@code contentH} tall. */
    public static float outerH(Ui ui, float contentH, boolean titled) {
        return contentH + 2 * Theme.PANEL_PAD + (titled ? ui.cap(ui.game.fonts.body) + Theme.PANEL_TITLE_GAP : 0);
    }

    @Override
    public void shapes(Ui ui) {
        ui.chrome.panel(ui.game.shapes, box.x(), box.y(), box.w(), box.h(), border);
    }

    @Override
    public void text(Ui ui) {
        if (title != null) {
            ui.text(ui.game.fonts.body, Palette.ACTIVE, title, box.x() + Theme.PANEL_PAD, box.top() - Theme.PANEL_PAD);
        }
    }
}
