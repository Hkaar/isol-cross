// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;
import java.util.List;

/** A centred menu over a dimmed screen: banner title, option rows, an optional message and help line. */
public final class Modal implements Widget {
    private static final float TOP_CLEARANCE = 36;

    private final List<MenuOption> options;
    private final OptionList list;
    private Box box = new Box(0, 0, 0, 0);
    private String title = "", message = "", help = "";
    private Color messageColor = Palette.ACTIVE;
    private boolean messageAbove;
    private Banner banner;
    private float msgTop, helpTop;

    public Modal(List<MenuOption> options, MenuNav nav) {
        this.options = options;
        this.list = new OptionList(options, nav, () -> -1);
    }

    public void layout(Ui ui, String title, String message, Color messageColor, boolean messageAbove, String help,
                       float minW, float maxW) {
        var body = ui.game.fonts.body;
        this.title = title;
        this.message = message == null ? "" : message;
        this.messageColor = messageColor;
        this.messageAbove = messageAbove;
        this.help = help;
        float bannerW = ui.textWidth(ui.game.fonts.large, title) + 2 * Theme.BANNER_PAD_X;
        float maxRowW = 0;
        for (var o : options) maxRowW = Math.max(maxRowW, ui.textWidth(body, o.label()));
        float w = Math.max(minW, Math.min(maxW, Math.max(bannerW + 64, maxRowW + 104)));
        float inner = w - 2 * Theme.PANEL_PAD;
        float rowsH = options.size() * Theme.ROW_H;
        float msgH = this.message.isEmpty() ? 0 : ui.wrappedHeight(body, this.message, inner);
        float helpH = help.isEmpty() ? 0 : ui.wrappedHeight(body, help, inner);
        float h = TOP_CLEARANCE + rowsH + Theme.PANEL_PAD;
        if (msgH > 0) h += msgH + Theme.SPACE_M;
        if (helpH > 0) h += Theme.SPACE_M + helpH;
        float x = (Theme.W - w) / 2;
        float y = Math.min(Math.round((Theme.H - h) / 2f), 650 - h);
        box = new Box(x, y, w, h);
        banner = new Banner(title, y + h);
        float cursor = y + h - TOP_CLEARANCE;
        if (messageAbove && msgH > 0) {
            msgTop = cursor;
            cursor -= msgH + Theme.SPACE_M;
        }
        list.layout(new Box(x + Theme.PANEL_PAD, cursor - rowsH, inner, rowsH), Theme.ROW_H, Align.center, body);
        cursor -= rowsH;
        if (!messageAbove && msgH > 0) {
            msgTop = cursor - Theme.SPACE_M;
            cursor = msgTop - msgH;
        }
        helpTop = cursor - (helpH > 0 ? Theme.SPACE_M : 0);
    }

    @Override
    public void shapes(Ui ui) {
        var s = ui.game.shapes;
        s.setColor(Palette.OVERLAY);
        s.rect(0, 0, Theme.W, Theme.H);
        ui.chrome.panel(s, box.x(), box.y(), box.w(), box.h());
        banner.shapes(ui);
        list.shapes(ui);
    }

    @Override
    public void text(Ui ui) {
        var body = ui.game.fonts.body;
        banner.text(ui);
        list.text(ui);
        float inner = box.w() - 2 * Theme.PANEL_PAD;
        float x = box.x() + Theme.PANEL_PAD;
        if (!message.isEmpty()) {
            ui.glyphs.setText(body, message, messageColor, inner, Align.center, true);
            body.draw(ui.game.batch, ui.glyphs, x, msgTop);
        }
        if (!help.isEmpty()) {
            ui.glyphs.setText(body, help, Palette.TEXT_DIM, inner, Align.center, true);
            body.draw(ui.game.batch, ui.glyphs, x, helpTop);
        }
    }
}
