package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.run.DifficultyLevel;

/** Best depth and score for each difficulty level (spec §4.4). */
public final class RecordsScreen extends BaseScreen {
    @Override
    protected Audio.Track track() {
        return Audio.Track.MENU;
    }

    @Override
    protected boolean pausable() {
        return false;
    }

    public RecordsScreen(IsolsCross game) {
        super(game);
        addOption(t("back"), true, game::showMenu);
        preselect(0);
    }

    @Override
    protected String bannerTitle() {
        return t("menu.bestRecords");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        chrome.panel(s, 240, 230, 800, 360);
        layoutOptions(W / 2 - 150, 210, 300);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        float y = 548;
        for (var level : DifficultyLevel.values()) {
            var records = game.records(level);
            textCentered(game.fonts.body, Palette.TEXT_DIM, t("difficulty." + level), y);
            textCentered(game.fonts.large, Palette.TEXT, t("records.row", records.bestDepth(), records.bestScore()),
                    y - 28);
            y -= 66;
        }
        drawOptionText();
    }
}
