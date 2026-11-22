package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.combat.EnemyTier;
import com.isolscross.run.ChestOutcome;

/** Sealed Reliquary (Trapped Chest, spec §4.1). */
public final class ChestScreen extends BaseScreen {
    private String message = "";

    public ChestScreen(IsolsCross game) {
        super(game);
        tip("node.CHEST");
        addOption(t("chest.open"), true, this::open);
        addOption(t("leave"), true, game::finishNode);
    }

    private void open() {
        clearOptions();
        switch (game.run().openChest()) {
            case ChestOutcome.Safe safe -> {
                message = t("chest.safe", safe.gold(), safe.potions().isEmpty() ? t("hud.potions.none")
                        : t("potion." + safe.potions().get(0)));
                if (safe.dropped() > 0) message += " " + t("reward.dropped", safe.dropped());
                if (safe.item() != null) {
                    message += " " + t("reward.item", t("item." + safe.item()));
                    tip((safe.item().isRelic() ? "relic." : "item.") + safe.item());
                }
                if (safe.skill() != null) {
                    message += " " + t("reward.skill", t("skill." + safe.skill()));
                    tip("skill." + safe.skill());
                }
                addOption(t("continue"), true, game::finishNode);
            }
            case ChestOutcome.TrapWound wound -> {
                message = t("chest.wound", wound.hpLost());
                addOption(t("continue"), true, game::finishNode);
            }
            case ChestOutcome.TrapCurse curse -> {
                message = t("chest.curse", curse.burnTiles());
                addOption(t("continue"), true, game::finishNode);
            }
            case ChestOutcome.Mimic mimic -> {
                message = t("chest.mimic");
                addOption(t("chest.fight"), true, () -> game.startCombat(EnemyTier.MIMIC));
            }
        }
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        drawRunHudShapes(s, 80, 600, 400);
        layoutOptions(80, 470, 700);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        text(game.fonts.large, Palette.TEXT, t("node.CHEST"), 80, H - 30);
        drawRunHudText(80, 600);
        text(game.fonts.body, Palette.TEXT_DIM, t("chest.prompt"), 80, 500);
        drawOptionText();
        textWrapped(game.fonts.body, Palette.ACTIVE, message, 80, 340, 1100);
    }
}
