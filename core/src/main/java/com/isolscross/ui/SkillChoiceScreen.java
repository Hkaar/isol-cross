package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.items.SkillId;
import com.isolscross.ui.art.SpriteNames;

/** Run start: choose one of the three skills (spec §4.2). */
public final class SkillChoiceScreen extends BaseScreen {
    public SkillChoiceScreen(IsolsCross game) {
        super(game);
        for (var skill : SkillId.values()) {
            addOption(t("skill." + skill) + " (" + t("skill.cost", game.itemRules.skillCost(skill)) + ")", true,
                    () -> game.chooseStartingSkill(skill));
        }
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutOptions(160, 520, 960);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        text(game.fonts.large, Palette.TEXT, t("skillChoice.title"), 160, H - 60);
        text(game.fonts.body, Palette.TEXT_DIM, t("skillChoice.prompt"), 160, H - 110);
        drawOptionText();
        float y = 360;
        for (var skill : SkillId.values()) {
            game.sprites.draw(game.batch, SpriteNames.skill(skill), 160, y - 40, 3);
            textWrapped(game.fonts.body, Palette.TEXT, t("skill.desc." + skill), 230, y - 8, 880);
            y -= 80;
        }
    }
}
