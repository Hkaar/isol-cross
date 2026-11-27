package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.items.SkillId;
import com.isolscross.ui.art.SpriteNames;

/** Run start: choose one of the three skills (spec §4.2). */
public final class SkillChoiceScreen extends BaseScreen {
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
        layoutOptions(100, 570, 420);
        drawOptionShapes(s);
        chrome.panel(s, 560, 300, 660, 280);
    }

    @Override
    protected void drawText() {
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("skillChoice.prompt"), 600);
        drawOptionText();
        if (selectedOption() >= 0) shown = selectedOption();
        var skill = SkillId.values()[shown];
        game.sprites.draw(game.batch, SpriteNames.skill(skill), 584, 464, 6);
        text(game.fonts.large, Palette.ACTIVE, t("skill." + skill), 700, 556);
        textWrapped(game.fonts.body, Palette.TEXT, t("skill.desc." + skill), 700, 516, 500);
        text(game.fonts.small, Palette.TEXT_DIM, t("skill.cost", game.itemRules.skillCost(skill)), 700, 440);
    }
}
