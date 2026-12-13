// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;

/** A framed button over a {@link MenuOption}; its bounds are the option's. */
public final class Button implements Widget {
    private final MenuOption option;
    private final boolean active;
    private Color labelColor;

    public Button(MenuOption option, boolean active) {
        this.option = option;
        this.active = active;
    }

    /** Overrides the label colour (e.g. a pending delete confirmation). */
    public Button labelColor(Color c) { labelColor = c; return this; }

    public static float widthFor(Ui ui, String label) {
        float w = ui.textWidth(ui.game.fonts.body, label) + 2 * Theme.BUTTON_PAD_X;
        return Math.max(Theme.BUTTON_MIN_W, Math.min(Theme.BUTTON_MAX_W, w));
    }

    private boolean lit(Ui ui) {
        return option.enabled() && (active || option.bounds().contains(ui.pointer()));
    }

    @Override
    public void shapes(Ui ui) {
        var look = !option.enabled() ? Chrome.Look.DISABLED : lit(ui) ? Chrome.Look.HOVER : Chrome.Look.NORMAL;
        ui.chrome.button(ui.game.shapes, option.bounds(), look);
    }

    @Override
    public void text(Ui ui) {
        var b = option.bounds();
        var color = labelColor != null ? labelColor
                : !option.enabled() ? Palette.TEXT_DIM : lit(ui) ? Palette.ACTIVE : Palette.TEXT;
        var font = ui.game.fonts.body;
        float inner = b.width - 2 * Theme.BUTTON_PAD_X;
        float top = b.y + (b.height + ui.cap(font)) / 2;
        ui.textFit(font, color, option.label(), b.x + Theme.BUTTON_PAD_X, top, inner, Align.center);
    }
}
