// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.isolscross.ui.Palette;

/** The parchment title ribbon, centred horizontally. */
public final class Banner implements Widget {
    private final String title;
    private final float cy;

    public Banner(String title) { this(title, Theme.BANNER_CY); }

    public Banner(String title, float cy) {
        this.title = title;
        this.cy = cy;
    }

    @Override
    public void shapes(Ui ui) {
        float w = ui.textWidth(ui.game.fonts.large, title) + 2 * Theme.BANNER_PAD_X;
        ui.chrome.banner(ui.game.shapes, Theme.W / 2, cy, w, Theme.BANNER_H);
    }

    @Override
    public void text(Ui ui) {
        ui.game.fonts.large.setColor(Palette.PARCHMENT_INK);
        ui.game.fonts.large.draw(ui.game.batch, title, 0, cy + 12, Theme.W, com.badlogic.gdx.utils.Align.center, false);
    }
}
