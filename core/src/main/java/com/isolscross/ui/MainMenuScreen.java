package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.puzzle.ActionType;
import com.isolscross.ui.art.SpriteNames;

/** Title menu: continue or start a run, replay the guided fight, settings, and best records. */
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
        if (game.hasSave()) addOption(t("menu.continue"), true, game::continueRun);
        addOption(t("menu.newRun"), true, game::newRun);
        addOption(t("menu.tutorial"), true, game::replayTutorial);
        addOption(t("settings.title"), true, this::openSettings);
        addOption(t("menu.quit"), true, Gdx.app::exit);
    }

    private static final float PREVIEW_Y = 104;

    private static float previewX(ActionType type) {
        return W / 2 - 150 + type.ordinal() * 120;
    }

    @Override
    protected void drawUnder() {
        for (var type : ActionType.values()) SlotArt.pattern(game.batch, game.sprites, type, previewX(type), PREVIEW_Y, 60, 30);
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
        textCentered(game.fonts.large, Palette.TEXT, t("game.title"), 470);
        drawMenuListText(game.fonts.large);
        for (var type : ActionType.values()) {
            SlotArt.icon(game.batch, game.sprites, type, previewX(type) + 30, PREVIEW_Y + 15, 16);
        }
        var level = game.settings.difficulty();
        var records = game.records(level);
        textCentered(game.fonts.body, Palette.TEXT_DIM,
                t("menu.records", t("difficulty." + level), records.bestDepth(), records.bestScore()), 64);
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("menu.palettePreview"), 160);
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("menu.help"), 24);
    }
}
