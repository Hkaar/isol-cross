package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.ui.art.SpriteNames;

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
        addOption(t("menu.quit"), true, Gdx.app::exit);
        preselect(0);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutMenuList(W / 2, 430, 48);
        drawMenuListShapes(s, game.fonts.large);
    }

    @Override
    protected void drawText() {
        var logo = game.sprites.get(SpriteNames.LOGO);
        float lw = logo.getRegionWidth() * LOGO_SCALE;
        game.sprites.draw(game.batch, SpriteNames.LOGO, (W - lw) / 2, H - 40 - logo.getRegionHeight() * LOGO_SCALE,
                LOGO_SCALE);
        drawMenuListText(game.fonts.large);
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("menu.help"), 24);
    }
}
