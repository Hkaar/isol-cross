package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.DifficultyLevel;

/** Best depth and score for each difficulty level (spec §4.4). */
public final class RecordsScreen extends BaseScreen {
    private static final float PANEL_W = 740;
    private static final float PANEL_X = (W - PANEL_W) / 2;
    private static final float PANEL_TOP = 544;
    private static final float ROW_PITCH = 48;
    private static final float COL_PAD = 32;
    private static final float COL_PATH_W = 240;
    private static final float COL_DEPTH_W = 220;
    private static final float COL_SCORE_W = 216;

    @Override
    protected String backgroundName() {
        return "mainmenu";
    }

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
        addPrimaryOption(t("back"), true, game::showMenu);
        preselect(0);
    }

    @Override
    protected String bannerTitle() {
        return t("menu.bestRecords");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        float contentH = 44 + DifficultyLevel.values().length * ROW_PITCH + 8;
        panelForContent(s, PANEL_X, PANEL_TOP, PANEL_W, contentH);
        s.setColor(Palette.FRAME);
        s.rect(PANEL_X + COL_PAD, PANEL_TOP - 52, PANEL_W - 2 * COL_PAD, 2);
        layoutPrimaryOption(0);
        drawPrimaryOptionShape(s, 0);
    }

    @Override
    protected void drawText() {
        var body = game.fonts.body;
        float xPath = PANEL_X + COL_PAD;
        float xDepth = xPath + COL_PATH_W;
        float xScore = xDepth + COL_DEPTH_W;
        float headerY = PANEL_TOP - 24;
        body.setColor(Palette.ACTIVE);
        body.draw(game.batch, t("records.col.path"), xPath, headerY, COL_PATH_W, Align.left, false);
        body.draw(game.batch, t("records.col.depth"), xDepth, headerY, COL_DEPTH_W, Align.right, false);
        body.draw(game.batch, t("records.col.score"), xScore, headerY, COL_SCORE_W, Align.right, false);

        float rowY = PANEL_TOP - 76;
        for (var level : DifficultyLevel.values()) {
            var records = game.records(level);
            body.setColor(Palette.TEXT);
            body.draw(game.batch, t("difficulty." + level), xPath, rowY, COL_PATH_W, Align.left, false);
            body.setColor(records.bestDepth() > 0 ? Palette.TEXT : Palette.TEXT_DIM);
            body.draw(game.batch, Integer.toString(records.bestDepth()), xDepth, rowY, COL_DEPTH_W, Align.right, false);
            body.setColor(records.bestScore() > 0 ? Palette.ACTIVE : Palette.TEXT_DIM);
            body.draw(game.batch, Integer.toString(records.bestScore()), xScore, rowY, COL_SCORE_W, Align.right, false);
            rowY -= ROW_PITCH;
        }
        drawPrimaryOptionText(0);
    }
}
