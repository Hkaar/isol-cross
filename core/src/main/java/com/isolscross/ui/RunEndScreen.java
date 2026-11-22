package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.save.BestRecords;

/** Run summary after death (spec §4.4): depth, score breakdown, and local best records. */
public final class RunEndScreen extends BaseScreen {
    private final BestRecords.Update records;

    @Override
    protected Audio.Track track() {
        return Audio.Track.MENU;
    }

    public RunEndScreen(IsolsCross game, BestRecords.Update records) {
        super(game);
        this.records = records;
        addOption(t("end.newRun"), true, game::newRun);
        addOption(t("end.menu"), true, game::showMenu);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutOptions(W / 2 - 250, 210, 500);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var score = run.score();
        textCentered(game.fonts.title, Palette.TEXT, t("end.defeat"), 640);
        textCentered(game.fonts.large, Palette.TEXT, t("end.depth", run.floor()), 570);
        textCentered(game.fonts.large, Palette.ACTIVE, t("end.score", score.total()), 520);
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("end.breakdown", score.words(), score.enemies(), score.bosses()), 470);
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("end.nodes", run.nodesCleared()), 440);
        var best = records.records();
        textCentered(game.fonts.body, records.newDepth() ? Palette.ACTIVE : Palette.TEXT,
                t(records.newDepth() ? "end.newBestDepth" : "end.bestDepth", best.bestDepth()), 380);
        textCentered(game.fonts.body, records.newScore() ? Palette.ACTIVE : Palette.TEXT,
                t(records.newScore() ? "end.newBestScore" : "end.bestScore", best.bestScore()), 350);
        drawOptionText();
    }
}
