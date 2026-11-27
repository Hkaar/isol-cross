package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.combat.EnemyTier;
import com.isolscross.run.ChestOutcome;
import com.isolscross.ui.art.SpriteNames;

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
    protected String bannerTitle() {
        return t("node.CHEST");
    }

    @Override
    protected String topBarInfo() {
        return t("hud.score", game.run().score().total());
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutOptions(W / 2 - 260, 410, 520);
        drawOptionShapes(s);
        messageBox(s, message, 216);
    }

    @Override
    protected void drawText() {
        game.sprites.draw(game.batch, SpriteNames.NODE_CHEST, W / 2 - 64, 470, 8);
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("chest.prompt"), 452);
        drawOptionText();
        messageText(message, 216);
    }
}
