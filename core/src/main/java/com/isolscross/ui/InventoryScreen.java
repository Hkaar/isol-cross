package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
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
    protected void drawShapes(ShapeRenderer s) {
        drawRunHudShapes(s, 60, 640, 360);
        layoutOptions(760, 640, 460);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        text(game.fonts.large, Palette.TEXT, t("inventory.title"), 60, H - 20);
        drawRunHudText(60, 640);
        float y = 540;
        text(game.fonts.body, Palette.TEXT_DIM, t("inventory.equipped"), 60, y);
        y -= 30;
        for (var slot : EquipSlot.values()) {
            var item = run.equipped().get(slot);
            if (item != null) game.sprites.draw(game.batch, SpriteNames.item(item.id()), 60, y - 28, 2);
            text(game.fonts.small, Palette.TEXT_DIM, t("slot." + slot), 100, y);
            if (item != null) {
                text(game.fonts.body, Palette.TEXT, describe(item), 100, y - 14);
                textWrapped(game.fonts.small, Palette.TEXT_DIM, t("item.desc." + item.id()), 100, y - 36, 600);
            } else {
                text(game.fonts.body, Palette.TEXT_DIM, t("inventory.empty"), 100, y - 14);
            }
            y -= 70;
        }
        text(game.fonts.body, Palette.TEXT_DIM, t("inventory.relics"), 60, y);
        y -= 30;
        if (run.relics().isEmpty()) {
            text(game.fonts.small, Palette.TEXT_DIM, t("inventory.none"), 60, y);
            y -= 24;
        }
        for (var relic : run.relics()) {
            game.sprites.draw(game.batch, SpriteNames.item(relic), 60, y - 28, 2);
            text(game.fonts.body, Palette.TEXT, t("item." + relic), 100, y - 4);
            textWrapped(game.fonts.small, Palette.TEXT_DIM, t("item.desc." + relic), 100, y - 26, 600);
            y -= 48;
        }
        text(game.fonts.body, Palette.TEXT_DIM, t("inventory.skills"), 60, y);
        y -= 30;
        for (var skill : run.skills()) {
            game.sprites.draw(game.batch, SpriteNames.skill(skill), 60, y - 28, 2);
            text(game.fonts.body, Palette.TEXT, t("skill." + skill), 100, y - 4);
            textWrapped(game.fonts.small, Palette.TEXT_DIM, t("skill.desc." + skill), 100, y - 26, 600);
            y -= 48;
        }
        drawOptionText();
    }
}
