// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;

/** Large node art with a prompt line below it (Shrine, Reliquary). */
public final class SceneHeader implements Widget {
    private static final int SCALE = 8;
    private final String sprite;
    private final String prompt;

    public SceneHeader(String sprite, String prompt) {
        this.sprite = sprite;
        this.prompt = prompt;
    }

    private float spriteH(Ui ui) { return ui.game.sprites.get(sprite).getRegionHeight() * SCALE; }

    /** Top edge of the space below the prompt. */
    public float bottom(Ui ui) {
        return Theme.CONTENT_TOP - spriteH(ui) - Theme.SPACE_L - ui.cap(ui.game.fonts.body);
    }

    @Override
    public void shapes(Ui ui) {}

    @Override
    public void text(Ui ui) {
        float w = ui.game.sprites.get(sprite).getRegionWidth() * SCALE;
        float h = spriteH(ui);
        ui.sprite(sprite, Math.round((Theme.W - w) / 2), Theme.CONTENT_TOP - h, SCALE);
        float top = Theme.CONTENT_TOP - h - Theme.SPACE_L;
        var body = ui.game.fonts.body;
        ui.textFit(body, Palette.TEXT_DIM, prompt, Theme.MARGIN, top, Theme.W - 2 * Theme.MARGIN, Align.center);
    }
}
