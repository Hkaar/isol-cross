package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.SkillId;
import com.isolscross.ui.art.SpriteNames;

/** Run start: choose one of the three skills (spec §4.2). */
public final class SkillChoiceScreen extends BaseScreen {
    private static final float LIST_X = 100;
    private static final float LIST_TOP = 520;
    private static final float LIST_W = 420;
    private static final float PANEL_X = 540;
    private static final float PANEL_W = 640;
    private static final float PANEL_TOP = 520;
    private static final float INNER_PAD = 20;
    private static final int ICON_SCALE = 5;
    private static final float ICON_SIZE = 16 * ICON_SCALE;
    private static final float TEXT_X = PANEL_X + INNER_PAD + ICON_SIZE + 20;
    private static final float TEXT_W = PANEL_W - (TEXT_X - PANEL_X) - INNER_PAD;

    private int shown;

    public SkillChoiceScreen(IsolsCross game) {
        super(game);
        for (var skill : SkillId.values()) {
            addOption(t("skill." + skill) + " (" + t("skill.cost", game.itemRules.skillCost(skill)) + ")", true,
                    () -> game.chooseStartingSkill(skill));
        }
        preselect(0);
    }

    @Override
    protected String bannerTitle() {
        return t("skillChoice.title");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutOptions(LIST_X, LIST_TOP, LIST_W);
        drawOptionShapes(s);
        if (selectedOption() >= 0) shown = selectedOption();
        var skill = SkillId.values()[shown];
        float descH = wrappedHeight(game.fonts.body, t("skill.desc." + skill), TEXT_W);
        float innerH = Math.max(ICON_SIZE, 64 + descH);
        panelForContent(s, PANEL_X, PANEL_TOP, PANEL_W, innerH + 16);
    }

    @Override
    protected void drawText() {
        textFit(game.fonts.body, Palette.TEXT_DIM, t("skillChoice.prompt"), 64, 596, W - 128, Align.center);
        drawOptionText();
        if (selectedOption() >= 0) shown = selectedOption();
        var skill = SkillId.values()[shown];
        game.sprites.draw(game.batch, SpriteNames.skill(skill), PANEL_X + INNER_PAD, PANEL_TOP - INNER_PAD - ICON_SIZE,
                ICON_SCALE);
        text(game.fonts.large, Palette.ACTIVE, t("skill." + skill), TEXT_X, PANEL_TOP - 20);
        game.sprites.draw(game.batch, SpriteNames.ICON_FAITH, TEXT_X, PANEL_TOP - 70, 1);
        text(game.fonts.body, Palette.FAITH, t("skill.cost", game.itemRules.skillCost(skill)), TEXT_X + 22, PANEL_TOP - 54);
        textWrapped(game.fonts.body, Palette.TEXT, t("skill.desc." + skill), TEXT_X, PANEL_TOP - 84, TEXT_W);
    }
}
