package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemState;
import com.isolscross.ui.art.SpriteNames;

/** Equipment, relics, and skills; equipment can be swapped here between nodes (spec §4.2). */
public final class InventoryScreen extends BaseScreen {
    public InventoryScreen(IsolsCross game) {
        super(game);
        rebuild();
    }

    private void rebuild() {
        clearOptions();
        var run = game.run();
        for (var item : run.equipment()) {
            var slot = item.id().slot();
            var equipped = run.equipped().get(slot);
            boolean isEquipped = equipped != null && equipped.id() == item.id();
            addOption(t(isEquipped ? "inventory.unequip" : "inventory.equip", t("item." + item.id())), true, () -> {
                if (isEquipped) run.unequip(slot);
                else run.equip(item.id());
                rebuild();
            });
        }
        addOption(t("back"), true, game::showMap);
    }

    String describe(ItemState item) {
        var sb = new StringBuilder(t("item." + item.id()));
        if (item.strengthens() > 0) sb.append(" ").append(t("inventory.strengthened", item.strengthens()));
        for (var i : item.inscriptions()) sb.append(" [").append(t("inscription." + i)).append("]");
        return sb.toString();
    }

    @Override
    protected String bannerTitle() {
        return t("inventory.title");
    }

    @Override
    protected String topBarInfo() {
        return t("hud.score", game.run().score().total());
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        chrome.panel(s, 40, 388, 680, 216);
        chrome.panel(s, 40, 208, 680, 168);
        chrome.panel(s, 40, 28, 680, 168);
        layoutOptions(760, 604, 480);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var body = game.fonts.body;
        var small = game.fonts.small;
        text(body, Palette.ACTIVE, t("inventory.equipped"), 56, 592);
        float top = 568;
        for (var slot : EquipSlot.values()) {
            var item = run.equipped().get(slot);
            text(small, Palette.TEXT_DIM, t("slot." + slot), 112, top);
            if (item != null) {
                game.sprites.draw(game.batch, SpriteNames.item(item.id()), 56, top - 48, 3);
                textFit(body, Palette.TEXT, describe(item), 112, top - 14, 720 - PAD - 112, Align.left);
                textWrapped(small, Palette.TEXT_DIM, t("item.desc." + item.id()), 112, top - 34, 520);
            } else {
                text(body, Palette.TEXT_DIM, t("inventory.empty"), 112, top - 14);
            }
            top -= 64;
        }
        text(body, Palette.ACTIVE, t("inventory.relics"), 56, 364);
        top = 346;
        if (run.relics().isEmpty()) text(small, Palette.TEXT_DIM, t("inventory.none"), 56, top);
        for (var relic : run.relics()) {
            game.sprites.draw(game.batch, SpriteNames.item(relic), 56, top - 32, 2);
            text(body, Palette.TEXT, t("item." + relic), 100, top - 2);
            textWrapped(small, Palette.TEXT_DIM, t("item.desc." + relic), 100, top - 22, 520);
            top -= 44;
        }
        text(body, Palette.ACTIVE, t("inventory.skills"), 56, 184);
        top = 166;
        for (var skill : run.skills()) {
            game.sprites.draw(game.batch, SpriteNames.skill(skill), 56, top - 32, 2);
            text(body, Palette.TEXT, t("skill." + skill), 100, top - 2);
            textWrapped(small, Palette.TEXT_DIM, t("skill.desc." + skill), 100, top - 22, 520);
            top -= 44;
        }
        drawOptionText();
    }
}
