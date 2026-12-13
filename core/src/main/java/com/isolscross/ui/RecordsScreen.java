// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Panel;
import com.isolscross.ui.kit.Theme;

/** Best depth and score for each difficulty level (spec §4.4). */
public final class RecordsScreen extends BaseScreen {
    private static final float PANEL_W = 680;
    private static final float ROW_PITCH = 44;
    private static final float COL_PATH_W = 260;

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

    private Panel panel() {
        float contentH = ui.cap(game.fonts.body) + Theme.SPACE_S + 2 + Theme.SPACE_M
                + DifficultyLevel.values().length * ROW_PITCH;
        return new Panel(Box.fromTop((W - PANEL_W) / 2, Theme.CONTENT_TOP, PANEL_W, Panel.outerH(ui, contentH, false)));
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var panel = panel();
        panel.shapes(ui);
        var c = panel.content(ui);
        s.setColor(Palette.FRAME);
        s.rect(c.x(), c.top() - ui.cap(game.fonts.body) - Theme.SPACE_S - 2, c.w(), 2);
    }

    @Override
    protected void drawText() {
        var body = game.fonts.body;
        var c = panel().content(ui);
        float numW = (c.w() - COL_PATH_W) / 2;
        var path = c.takeLeft(COL_PATH_W);
        var depth = new Box(c.x() + COL_PATH_W, c.y(), numW, c.h());
        var score = new Box(depth.right(), c.y(), c.right() - depth.right(), c.h());
        float cap = ui.cap(body);
        float headTop = c.top() - cap;
        ui.label(body, Palette.ACTIVE, t("records.col.path"), new Box(path.x(), headTop, path.w(), cap), Align.left);
        ui.label(body, Palette.ACTIVE, t("records.col.depth"), new Box(depth.x(), headTop, depth.w(), cap), Align.right);
        ui.label(body, Palette.ACTIVE, t("records.col.score"), new Box(score.x(), headTop, score.w(), cap), Align.right);
        float rowTop = headTop - Theme.SPACE_S - 2 - Theme.SPACE_M;
        for (var level : DifficultyLevel.values()) {
            var records = game.records(level);
            float y = rowTop - ROW_PITCH;
            ui.label(body, Palette.TEXT, t("difficulty." + level), new Box(path.x(), y, path.w(), ROW_PITCH), Align.left);
            ui.label(body, records.bestDepth() > 0 ? Palette.TEXT : Palette.TEXT_DIM, Integer.toString(records.bestDepth()),
                    new Box(depth.x(), y, depth.w(), ROW_PITCH), Align.right);
            ui.label(body, records.bestScore() > 0 ? Palette.ACTIVE : Palette.TEXT_DIM, Integer.toString(records.bestScore()),
                    new Box(score.x(), y, score.w(), ROW_PITCH), Align.right);
            rowTop = y;
        }
    }
}
