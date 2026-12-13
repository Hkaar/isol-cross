// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;
import com.isolscross.ui.art.SpriteNames;

/** The first-sight tip: the white Undertale frame over a dimmed screen, with a dismiss line. */
public final class DialogueBox implements Widget {
    private String text = "";
    private float blink;

    public DialogueBox set(String text, float blink) {
        this.text = text;
        this.blink = blink;
        return this;
    }

    private float textH(Ui ui) {
        return ui.wrappedHeight(ui.game.fonts.body, text, Theme.DIALOGUE_W - 2 * Theme.DIALOGUE_PAD_X);
    }

    private float height(Ui ui) {
        return Math.max(Theme.DIALOGUE_MIN_H, Theme.DIALOGUE_PAD_Y + textH(ui) + Theme.SPACE_M
                + ui.cap(ui.game.fonts.body) + Theme.DIALOGUE_PAD_Y);
    }

    @Override
    public void shapes(Ui ui) {
        var s = ui.game.shapes;
        float h = height(ui);
        float x = (Theme.W - Theme.DIALOGUE_W) / 2;
        float y = Theme.MARGIN;
        s.setColor(Palette.TIP_BACKDROP);
        s.rect(0, 0, Theme.W, Theme.H);
        ui.chrome.dialogueBox(s, x, y, Theme.DIALOGUE_W, h);
    }

    @Override
    public void text(Ui ui) {
        var body = ui.game.fonts.body;
        float h = height(ui);
        float x = (Theme.W - Theme.DIALOGUE_W) / 2;
        float y = Theme.MARGIN;
        ui.textWrapped(body, Palette.TEXT, text, x + Theme.DIALOGUE_PAD_X, y + h - Theme.DIALOGUE_PAD_Y,
                Theme.DIALOGUE_W - 2 * Theme.DIALOGUE_PAD_X);
        var row = new Box(x, y + Theme.DIALOGUE_PAD_Y, Theme.DIALOGUE_W - 40, ui.cap(body));
        ui.label(body, Palette.TEXT_DIM, ui.t("tip.dismiss"), row, Align.right);
        if (blink % 1.2f < 0.85f) ui.sprite(SpriteNames.ARROW_DOWN, x + Theme.DIALOGUE_W - 24 - 7, y + 8, 1);
    }
}
