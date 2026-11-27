package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.save.BestRecords;
import java.math.BigDecimal;

/** Run summary after death (spec §4.4): difficulty, depth, score breakdown, and the level's best records. */
public final class RunEndScreen extends BaseScreen {
    private final BestRecords.Update records;

    @Override
    protected Audio.Track track() {
        return Audio.Track.MENU;
    }

    public RunEndScreen(IsolsCross game, BestRecords.Update records) {
        super(game);
        this.records = records;
        addOption(t("end.newRun"), true, game::showSaveSlots);
        addOption(t("end.menu"), true, game::showMenu);
        preselect(0);
    }

    @Override
    protected String bannerTitle() {
        return t("end.defeat");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        chrome.panel(s, 340, 192, 600, 416);
        layoutOptions(W / 2 - 250, 300, 500);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var score = run.score();
        var difficulty = run.difficulty();
        var multiplier = BigDecimal.valueOf(difficulty.scoreMultiplier()).stripTrailingZeros().toPlainString();
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("end.difficulty", t("difficulty." + difficulty.level())), 584);
        textCentered(game.fonts.large, Palette.TEXT, t("end.depth", run.floor()), 556);
        textCentered(game.fonts.large, Palette.ACTIVE, t("end.score", run.finalScore()), 508);
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("end.breakdown", score.words(), score.enemies(), score.bosses()), 462);
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("end.multiplier", multiplier), 434);
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("end.nodes", run.nodesCleared()), 406);
        var best = records.records();
        textCentered(game.fonts.body, records.newDepth() ? Palette.ACTIVE : Palette.TEXT,
                t(records.newDepth() ? "end.newBestDepth" : "end.bestDepth", best.bestDepth()), 366);
        textCentered(game.fonts.body, records.newScore() ? Palette.ACTIVE : Palette.TEXT,
                t(records.newScore() ? "end.newBestScore" : "end.bestScore", best.bestScore()), 336);
        drawOptionText();
    }
}
