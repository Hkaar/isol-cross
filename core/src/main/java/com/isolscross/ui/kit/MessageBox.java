// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.isolscross.ui.Palette;

/** A framed one-off result message sized to its text, centred on x; draws nothing when blank. */
public final class MessageBox implements Widget {
    private final String msg;
    private final float top;

    public MessageBox(String msg, float top) {
        this.msg = msg;
        this.top = top;
    }

    private boolean blank() { return msg == null || msg.isBlank(); }

    private Box box(Ui ui) {
        float w = Math.max(360, Math.min(1000, ui.textWidth(ui.game.fonts.body, msg) + 2 * Theme.PANEL_PAD));
        float h = ui.wrappedHeight(ui.game.fonts.body, msg, w - 2 * Theme.PANEL_PAD) + 2 * Theme.PANEL_PAD;
        return Box.fromTop(Math.round((Theme.W - w) / 2), top, w, h);
    }

    @Override
    public void shapes(Ui ui) {
        if (blank()) return;
        var b = box(ui);
        ui.chrome.panel(ui.game.shapes, b.x(), b.y(), b.w(), b.h());
    }

    @Override
    public void text(Ui ui) {
        if (blank()) return;
        var b = box(ui).inset(Theme.PANEL_PAD);
        ui.textWrapped(ui.game.fonts.body, Palette.ACTIVE, msg, b.x(), b.top(), b.w());
    }
}
