package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.run.DifficultyLevel;

/** Run start: choose one of the five difficulty levels, locked for the run (spec §4.7). */
public final class DifficultyScreen extends BaseScreen {
    private int shown;

    public DifficultyScreen(IsolsCross game) {
        super(game);
        var last = game.settings.difficulty();
        for (var level : DifficultyLevel.values()) {
            var label = t("difficulty." + level) + (level == last ? " " + t("difficulty.current") : "");
            addOption(label, true, () -> game.startRun(level));
        }
        shown = last.ordinal();
        preselect(shown);
    }

    @Override
    protected String bannerTitle() {
        return t("difficulty.title");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutOptions(100, 570, 420);
        drawOptionShapes(s);
        chrome.panel(s, 560, 300, 660, 280);
    }

    @Override
    protected void drawText() {
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("difficulty.prompt"), 600);
        drawOptionText();
        if (selectedOption() >= 0) shown = selectedOption();
        var level = DifficultyLevel.values()[shown];
        text(game.fonts.large, Palette.ACTIVE, t("difficulty." + level), 584, 564);
        textWrapped(game.fonts.body, Palette.TEXT, t("difficulty.desc." + level), 584, 520, 612);
    }
}
