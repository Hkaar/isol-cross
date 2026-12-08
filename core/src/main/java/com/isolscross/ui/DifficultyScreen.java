package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.DifficultyLevel;
import java.math.BigDecimal;

/** Run start: choose one of the five difficulty levels, locked for the run (spec §4.7). */
public final class DifficultyScreen extends BaseScreen {
    private static final float LIST_X = 120;
    private static final float LIST_TOP = 520;
    private static final float LIST_W = 380;
    private static final float PANEL_X = 520;
    private static final float PANEL_W = 640;
    private static final float PANEL_TOP = 520;
    private static final float INNER_PAD = 20;

    private int shown;

    @Override
    protected String backgroundName() {
        return "mainmenu";
    }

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
        layoutOptions(LIST_X, LIST_TOP, LIST_W);
        drawOptionShapes(s);
        if (selectedOption() >= 0) shown = selectedOption();
        var level = DifficultyLevel.values()[shown];
        float descH = wrappedHeight(game.fonts.body, t("difficulty.desc." + level), PANEL_W - 2 * INNER_PAD);
        panelForContent(s, PANEL_X, PANEL_TOP, PANEL_W, 80 + descH);
    }

    @Override
    protected void drawText() {
        textFit(game.fonts.body, Palette.TEXT_DIM, t("difficulty.prompt"), 64, 596, W - 128, Align.center);
        drawOptionText();
        if (selectedOption() >= 0) shown = selectedOption();
        var level = DifficultyLevel.values()[shown];
        var diff = game.runRules.difficulty(level);
        var mult = BigDecimal.valueOf(diff.scoreMultiplier()).stripTrailingZeros().toPlainString();
        float innerX = PANEL_X + INNER_PAD;
        float innerW = PANEL_W - 2 * INNER_PAD;
        text(game.fonts.large, Palette.ACTIVE, t("difficulty." + level), innerX, PANEL_TOP - 20);
        text(game.fonts.body, Palette.TEXT_DIM, t("difficulty.multiplier", mult), innerX, PANEL_TOP - 54);
        textWrapped(game.fonts.body, Palette.TEXT, t("difficulty.desc." + level), innerX, PANEL_TOP - 84, innerW);
    }
}
