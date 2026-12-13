// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.save.BestRecords;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Column;
import com.isolscross.ui.kit.Panel;
import com.isolscross.ui.kit.Theme;
import java.math.BigDecimal;

/** Run summary after death (spec §4.4): difficulty, depth, score breakdown, and the level's best records. */
public final class RunEndScreen extends BaseScreen {
    private static final float PANEL_W = 640;
    private static final int TABLE_ROWS = 5;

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

    private float contentH() {
        var body = game.fonts.body;
        var large = game.fonts.large;
        return ui.cap(body) + Theme.SPACE_M + ui.cap(large) + Theme.SPACE_M + ui.cap(large) + Theme.SPACE_L
                + TABLE_ROWS * ui.lineH(body) + Theme.SPACE_L + 2 * ui.lineH(body) + Theme.SPACE_L
                + menu.height(Theme.PICKER_ROW_H);
    }

    private Box panelBox() {
        return Box.fromTop((W - PANEL_W) / 2, Theme.CONTENT_TOP, PANEL_W, Panel.outerH(ui, contentH(), false));
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        new Panel(panelBox()).shapes(ui);
        layout();
        menu.shapes(ui);
    }

    /** Positions the option rows at the bottom of the panel content. */
    private void layout() {
        var c = panelBox().inset(Theme.PANEL_PAD);
        float h = menu.height(Theme.PICKER_ROW_H);
        menu.layout(new Box(c.x(), c.y(), c.w(), h), Theme.PICKER_ROW_H, Align.center, game.fonts.body);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var score = run.score();
        var difficulty = run.difficulty();
        var multiplier = BigDecimal.valueOf(difficulty.scoreMultiplier()).stripTrailingZeros().toPlainString();
        var body = game.fonts.body;
        var large = game.fonts.large;
        var c = panelBox().inset(Theme.PANEL_PAD);
        var col = new Column(c.x(), c.top(), c.w());
        ui.label(body, Palette.TEXT_DIM, t("end.difficulty", t("difficulty." + difficulty.level())),
                col.next(ui.cap(body)), Align.center);
        col.gap(Theme.SPACE_M);
        ui.label(large, Palette.TEXT, t("end.depth", run.floor()), col.next(ui.cap(large)), Align.center);
        col.gap(Theme.SPACE_M);
        ui.label(large, Palette.ACTIVE, t("end.score", run.finalScore()), col.next(ui.cap(large)), Align.center);
        col.gap(Theme.SPACE_L);
        String[][] rows = {
            {t("end.row.words"), Integer.toString(score.words())},
            {t("end.row.enemies"), Integer.toString(score.enemies())},
            {t("end.row.bosses"), Integer.toString(score.bosses())},
            {t("end.row.multiplier"), t("end.row.multiplierValue", multiplier)},
            {t("end.row.nodes"), Integer.toString(run.nodesCleared())},
        };
        for (var r : rows) {
            var row = col.next(ui.lineH(body)).inset(Theme.SPACE_XXL, 0);
            ui.label(body, Palette.TEXT_DIM, r[0], row, Align.left);
            ui.label(body, Palette.TEXT, r[1], row, Align.right);
        }
        col.gap(Theme.SPACE_L);
        var best = records.records();
        ui.label(body, records.newDepth() ? Palette.ACTIVE : Palette.TEXT,
                t(records.newDepth() ? "end.newBestDepth" : "end.bestDepth", best.bestDepth()),
                col.next(ui.lineH(body)), Align.center);
        ui.label(body, records.newScore() ? Palette.ACTIVE : Palette.TEXT,
                t(records.newScore() ? "end.newBestScore" : "end.bestScore", best.bestScore()),
                col.next(ui.lineH(body)), Align.center);
        menu.text(ui);
    }
}
