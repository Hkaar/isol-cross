// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.combat.EnemyTier;
import com.isolscross.run.ChestOutcome;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.MessageBox;
import com.isolscross.ui.kit.SceneHeader;
import com.isolscross.ui.kit.Theme;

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

    private SceneHeader header() {
        return new SceneHeader(SpriteNames.NODE_CHEST, t("chest.prompt"));
    }

    private float listTop() {
        return header().bottom(ui) - Theme.SPACE_XL;
    }

    private MessageBox messageBox() {
        return new MessageBox(message, listTop() - options().size() * Theme.PICKER_ROW_H - Theme.SPACE_XL);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        menu.layout(Box.fromTop((W - 640) / 2, listTop(), 640, options().size() * Theme.PICKER_ROW_H),
                Theme.PICKER_ROW_H, Align.center, game.fonts.body);
        menu.shapes(ui);
        messageBox().shapes(ui);
    }

    @Override
    protected void drawText() {
        header().text(ui);
        menu.text(ui);
        messageBox().text(ui);
    }
}
