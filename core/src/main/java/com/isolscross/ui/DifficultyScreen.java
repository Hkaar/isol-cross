// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Card;
import com.isolscross.ui.kit.Theme;
import java.math.BigDecimal;

/** Run start: choose one of the five difficulty levels, locked for the run (spec §4.7). */
public final class DifficultyScreen extends BaseScreen {
    private static final float LIST_W = 360;
    private static final float DETAIL_W = 640;
    private static final float GROUP_X = (W - (LIST_W + Theme.SPACE_XL + DETAIL_W)) / 2;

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

    private float promptH() {
        return ui.wrappedHeight(game.fonts.body, t("difficulty.prompt"), W - 2 * Theme.MARGIN);
    }

    private Card detail() {
        if (selectedOption() >= 0) shown = selectedOption();
        var level = DifficultyLevel.values()[shown];
        var mult = BigDecimal.valueOf(game.runRules.difficulty(level).scoreMultiplier()).stripTrailingZeros().toPlainString();
        return new Card().frame(Card.Frame.PANEL)
                .title(t("difficulty." + level), game.fonts.large, Palette.ACTIVE, 1)
                .subtitle(t("difficulty.multiplier", mult), Palette.TEXT_DIM, null)
                .body(t("difficulty.desc." + level), Palette.TEXT, 0);
    }

    private float listTop() {
        return Theme.CONTENT_TOP - promptH() - Theme.SPACE_XXL;
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        menu.layout(Box.fromTop(GROUP_X, listTop(), LIST_W, options().size() * Theme.PICKER_ROW_H),
                Theme.PICKER_ROW_H, Align.left, game.fonts.body);
        menu.shapes(ui);
        var card = detail();
        float x = GROUP_X + LIST_W + Theme.SPACE_XL;
        card.box(Box.fromTop(x, listTop(), DETAIL_W, card.measure(ui, DETAIL_W))).shapes(ui);
    }

    @Override
    protected void drawText() {
        ui.textFit(game.fonts.body, Palette.TEXT_DIM, t("difficulty.prompt"), Theme.MARGIN, Theme.CONTENT_TOP,
                W - 2 * Theme.MARGIN, Align.center);
        menu.text(ui);
        var card = detail();
        float x = GROUP_X + LIST_W + Theme.SPACE_XL;
        card.box(Box.fromTop(x, listTop(), DETAIL_W, card.measure(ui, DETAIL_W))).text(ui);
    }
}
