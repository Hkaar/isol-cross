// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.SkillId;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Card;
import com.isolscross.ui.kit.Theme;

/** Run start: choose one of the three skills (spec §4.2). */
public final class SkillChoiceScreen extends BaseScreen {
    private static final float LIST_W = 360;
    private static final float DETAIL_W = 640;
    private static final float GROUP_X = (W - (LIST_W + Theme.SPACE_XL + DETAIL_W)) / 2;
    private static final int ICON_SCALE = 5;

    private int shown;

    public SkillChoiceScreen(IsolsCross game) {
        super(game);
        for (var skill : SkillId.values()) {
            addOption(t("skill." + skill), true, () -> game.chooseStartingSkill(skill));
        }
        preselect(0);
    }

    @Override
    protected String bannerTitle() {
        return t("skillChoice.title");
    }

    private float listTop() {
        return Theme.CONTENT_TOP - ui.wrappedHeight(game.fonts.body, t("skillChoice.prompt"), W - 2 * Theme.MARGIN)
                - Theme.SPACE_XXL;
    }

    private Card detail() {
        if (selectedOption() >= 0) shown = selectedOption();
        var skill = SkillId.values()[shown];
        return new Card().frame(Card.Frame.PANEL).icon(SpriteNames.skill(skill), ICON_SCALE)
                .title(t("skill." + skill), game.fonts.large, Palette.ACTIVE, 2)
                .subtitle(t("skill.cost", game.itemRules.skillCost(skill)), Palette.FAITH, SpriteNames.ICON_FAITH)
                .body(t("skill.desc." + skill), Palette.TEXT, 0);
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
        ui.textFit(game.fonts.body, Palette.TEXT_DIM, t("skillChoice.prompt"), Theme.MARGIN, Theme.CONTENT_TOP,
                W - 2 * Theme.MARGIN, Align.center);
        menu.text(ui);
        var card = detail();
        float x = GROUP_X + LIST_W + Theme.SPACE_XL;
        card.box(Box.fromTop(x, listTop(), DETAIL_W, card.measure(ui, DETAIL_W))).text(ui);
    }
}
