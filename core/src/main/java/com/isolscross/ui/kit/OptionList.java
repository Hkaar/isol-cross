// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;
import java.util.List;
import java.util.function.IntSupplier;

/** A vertical list of selectable rows with a soul cursor on the selected one. */
public final class OptionList implements Widget {
    private final List<MenuOption> options;
    private final MenuNav nav;
    private final IntSupplier skipIndex;
    private int align = Align.left;
    private BitmapFont font;

    public OptionList(List<MenuOption> options, MenuNav nav, IntSupplier skipIndex) {
        this.options = options;
        this.nav = nav;
        this.skipIndex = skipIndex;
    }

    /** Fills the bounds of every non-skipped option with consecutive rows from the top of {@code area}. */
    public void layout(Box area, float rowH, int align, BitmapFont font) {
        this.align = align;
        this.font = font;
        float top = area.top();
        int skip = skipIndex.getAsInt();
        for (int i = 0; i < options.size(); i++) {
            if (i == skip) continue;
            Box.fromTop(area.x(), top, area.w(), rowH).into(options.get(i).bounds());
            top -= rowH;
        }
    }

    public float height(float rowH) {
        int skip = skipIndex.getAsInt();
        return (options.size() - (skip >= 0 && skip < options.size() ? 1 : 0)) * rowH;
    }

    @Override
    public void shapes(Ui ui) {
        int i = nav.selected();
        if (i < 0 || i >= options.size() || i == skipIndex.getAsInt() || !options.get(i).enabled()) return;
        var o = options.get(i);
        var b = o.bounds();
        if (align == Align.left) {
            ui.queueCursor(b.x + Theme.CURSOR_INSET, b.y + b.height / 2);
            return;
        }
        float maxW = b.width - 2 * Theme.LIST_TEXT_INSET;
        var f = ui.fitFont(o.label(), maxW, font);
        float half = Math.min(ui.textWidth(f, o.label()), maxW) / 2;
        ui.queueCursor(b.x + b.width / 2 - half - 20, b.y + b.height / 2);
    }

    @Override
    public void text(Ui ui) {
        ui.flushCursor();
        float cap = ui.cap(font);
        int skip = skipIndex.getAsInt();
        for (int i = 0; i < options.size(); i++) {
            if (i == skip) continue;
            var o = options.get(i);
            var b = o.bounds();
            var color = !o.enabled() ? Palette.TEXT_DIM : i == nav.selected() ? Palette.ACTIVE : Palette.TEXT;
            float top = b.y + (b.height + cap) / 2;
            if (align == Align.left) {
                ui.textFit(font, color, o.label(), b.x + Theme.LIST_TEXT_INSET, top,
                        b.width - Theme.LIST_TEXT_INSET - Theme.SPACE_S, Align.left);
            } else {
                ui.textFit(font, color, o.label(), b.x + Theme.LIST_TEXT_INSET, top,
                        b.width - 2 * Theme.LIST_TEXT_INSET, Align.center);
            }
        }
    }
}
