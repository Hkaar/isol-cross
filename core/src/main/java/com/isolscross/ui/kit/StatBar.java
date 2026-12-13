// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.Color;

/** A framed fill bar with a centred label. */
public final class StatBar implements Widget {
    private final Box box;
    private final float fill;
    private final Color color;
    private final String label;

    public StatBar(Box box, float fill, Color color, String label) {
        this.box = box;
        this.fill = fill;
        this.color = color;
        this.label = label;
    }

    @Override
    public void shapes(Ui ui) {
        Hud.bar(ui.game.shapes, box.x(), box.y(), box.w(), box.h(), fill, color);
    }

    @Override
    public void text(Ui ui) {
        ui.barDecor(box.x(), box.y(), box.w(), box.h(), null);
        ui.barLabel(ui.game.fonts.body, label, box.x(), box.y(), box.w(), box.h());
    }
}
