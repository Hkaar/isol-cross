// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.Credits;
import com.isolscross.IsolsCross;
import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Theme;

/** Title menu: pick a saved descent, view best records, replay the guided fight, settings. */
public final class MainMenuScreen extends BaseScreen {
    private static final int LOGO_SCALE = 5;

    @Override
    protected boolean pausable() {
        return false;
    }

    @Override
    protected Audio.Track track() {
        return Audio.Track.MENU;
    }

    public MainMenuScreen(IsolsCross game) {
        super(game);
        addOption(t("menu.play"), true, game::showSaveSlots);
        addOption(t("menu.bestRecords"), true, game::showRecords);
        addOption(t("menu.tutorial"), true, game::replayTutorial);
        addOption(t("settings.title"), true, this::openSettings);
        addOption(t("controls.title"), true, this::openControls);
        addOption(t("menu.quit"), true, Gdx.app::exit);
        preselect(0);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        menu.layout(new Box(W / 2 - 380, 440 - 6 * Theme.MENU_ROW_H, 760, 6 * Theme.MENU_ROW_H), Theme.MENU_ROW_H,
                Align.center, game.fonts.large);
        menu.shapes(ui);
    }

    @Override
    protected void drawText() {
        var logo = game.sprites.get(SpriteNames.LOGO);
        float lw = logo.getRegionWidth() * LOGO_SCALE;
        ui.sprite(SpriteNames.LOGO, (W - lw) / 2, H - 40 - logo.getRegionHeight() * LOGO_SCALE, LOGO_SCALE);
        menu.text(ui);
        var body = game.fonts.body;
        float y2 = Theme.MARGIN + ui.cap(body);
        ui.text(body, Palette.TEXT_DIM, t("menu.credits", Credits.NAME_2, Credits.NIM_2), Theme.MARGIN, y2);
        ui.text(body, Palette.TEXT_DIM, t("menu.credits", Credits.NAME_1, Credits.NIM_1), Theme.MARGIN,
                y2 + ui.lineH(body));
    }
}
