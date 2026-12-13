// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.EquipSlot;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.MessageBox;
import com.isolscross.ui.kit.SceneHeader;
import com.isolscross.ui.kit.Theme;

/** Shrine (Campfire): choose one of Rest, Re-forge, or Pray (spec §4.1). */
public final class CampfireScreen extends BaseScreen {
    private String message = "";

    public CampfireScreen(IsolsCross game) {
        super(game);
        tip("node.CAMPFIRE");
        mainMenu();
    }

    private void mainMenu() {
        clearOptions();
        var run = game.run();
        int heal = (int) Math.floor(run.maxHp() * run.rules().campfireRestFraction());
        addOption(t("campfire.rest", heal), true, this::rest);
        boolean anyReforge = false;
        for (var slot : EquipSlot.values()) anyReforge |= run.canReforge(slot);
        addOption(t(anyReforge ? "campfire.reforge" : "campfire.reforge.unavailable"), anyReforge, this::reforgeMenu);
        if (run.canPray()) addOption(t("campfire.pray"), true, this::pray);
        addOption(t("leave"), true, game::finishNode);
    }

    private void rest() {
        done(t("campfire.rested", game.run().rest()));
    }

    private void pray() {
        var learned = game.run().pray();
        if (learned.isPresent()) {
            done(t("campfire.prayed", t("skill." + learned.get())));
            tip("skill." + learned.get());
        } else {
            mainMenu();
        }
    }

    private void reforgeMenu() {
        clearOptions();
        message = t("campfire.reforgePrompt");
        var run = game.run();
        for (var slot : EquipSlot.values()) {
            var item = run.equipped().get(slot);
            if (item == null || !run.canReforge(slot)) continue;
            addOption(t("campfire.reforgeItem", t("item." + item.id()), item.reforges(), 2), true,
                    () -> reforgeChoice(slot));
        }
        addOption(t("back"), true, () -> {
            message = "";
            mainMenu();
        });
    }

    private void reforgeChoice(EquipSlot slot) {
        clearOptions();
        var item = game.run().equipped().get(slot);
        message = t("campfire.reforgeWhich", t("item." + item.id()));
        addOption(t("campfire.strengthen"), true, () -> {
            var after = game.run().strengthen(slot);
            done(t("campfire.strengthened", t("item." + after.id()), game.itemRules.primary(after)));
        });
        addOption(t("campfire.inscribe"), true, () -> {
            var after = game.run().inscribe(slot);
            var added = after.inscriptions().get(after.inscriptions().size() - 1);
            done(t("campfire.inscribed", t("item." + after.id()), t("inscription." + added)));
        });
        addOption(t("back"), true, this::reforgeMenu);
    }

    private void done(String text) {
        message = text;
        clearOptions();
        addOption(t("continue"), true, game::finishNode);
    }

    @Override
    protected String bannerTitle() {
        return t("node.CAMPFIRE");
    }

    @Override
    protected String topBarInfo() {
        return t("hud.score", game.run().score().total());
    }

    private SceneHeader header() {
        return new SceneHeader(SpriteNames.NODE_CAMPFIRE, t("campfire.prompt"));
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
