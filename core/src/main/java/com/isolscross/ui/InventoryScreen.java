package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemState;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.List;

/** Equipment, relics, and skills; equipment can be swapped here between nodes (spec §4.2). */
public final class InventoryScreen extends BaseScreen {
    private static final Rectangle RELICS = new Rectangle(40, 208, 680, 168);
    private static final Rectangle SKILLS = new Rectangle(40, 28, 680, 168);
    private static final float ROW_H = 56;
    private static final float LIST_H = 126;
    private static final float WHEEL_PIXELS = 40;

    /** Scroll offsets in pixels, 0 at the top of each list. */
    private float relicScroll;
    private float skillScroll;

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
    protected boolean onScroll(float amountY) {
        float y = pointer().y;
        if (y >= RELICS.y && y <= RELICS.y + RELICS.height) {
            relicScroll = MathUtils.clamp(relicScroll + amountY * WHEEL_PIXELS, 0, maxScroll(game.run().relics().size()));
            return true;
        }
        if (y >= SKILLS.y && y <= SKILLS.y + SKILLS.height) {
            skillScroll = MathUtils.clamp(skillScroll + amountY * WHEEL_PIXELS, 0, maxScroll(game.run().skills().size()));
            return true;
        }
        return false;
    }

    private static float maxScroll(int rows) {
        return Math.max(0, rows * ROW_H - LIST_H);
    }

    private void scrollBar(ShapeRenderer s, Rectangle panel, int rows, float scroll) {
        float max = maxScroll(rows);
        if (max <= 0) return;
        float thumb = LIST_H * LIST_H / (LIST_H + max);
        s.setColor(Palette.EDGE_DARK);
        s.rect(panel.x + panel.width - 12, panel.y + 4, 4, LIST_H);
        s.setColor(Palette.ACTIVE);
        s.rect(panel.x + panel.width - 12, panel.y + 4 + LIST_H - thumb - (LIST_H - thumb) * scroll / max, 4, thumb);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var run = game.run();
        chrome.panel(s, 40, 388, 680, 216);
        chrome.panel(s, RELICS.x, RELICS.y, RELICS.width, RELICS.height);
        chrome.panel(s, SKILLS.x, SKILLS.y, SKILLS.width, SKILLS.height);
        scrollBar(s, RELICS, run.relics().size(), relicScroll);
        scrollBar(s, SKILLS, run.skills().size(), skillScroll);
        layoutOptions(760, 604, 480);
        drawOptionShapes(s);
    }

    private record Row(String sprite, String name, String desc) {}

    private void drawList(Rectangle panel, List<Row> rows, float scroll, String emptyKey) {
        var body = game.fonts.body;
        var small = game.fonts.small;
        float top = panel.y + panel.height - 38;
        if (rows.isEmpty()) text(small, Palette.TEXT_DIM, t(emptyKey), 56, top - 12);
        beginClip(panel.x + 4, panel.y + 4, panel.width - 20, LIST_H);
        for (int i = 0; i < rows.size(); i++) {
            float rowTop = top + scroll - i * ROW_H;
            if (rowTop < panel.y || rowTop - ROW_H > top) continue;
            var row = rows.get(i);
            game.sprites.draw(game.batch, row.sprite(), 56, rowTop - 50, 3);
            text(body, Palette.TEXT, row.name(), 116, rowTop - 10);
            textWrapped(small, Palette.TEXT_DIM, row.desc(), 116, rowTop - 28, 540);
        }
        endClip();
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
        text(body, Palette.ACTIVE, t("inventory.relics"), 56, RELICS.y + RELICS.height - 12);
        var relicRows = new ArrayList<Row>();
        for (var relic : run.relics()) {
            relicRows.add(new Row(SpriteNames.item(relic), t("item." + relic), t("item.desc." + relic)));
        }
        drawList(RELICS, relicRows, relicScroll, "inventory.none");
        text(body, Palette.ACTIVE, t("inventory.skills"), 56, SKILLS.y + SKILLS.height - 12);
        var skillRows = new ArrayList<Row>();
        for (var skill : run.skills()) {
            skillRows.add(new Row(SpriteNames.skill(skill), t("skill." + skill), t("skill.desc." + skill)));
        }
        drawList(SKILLS, skillRows, skillScroll, "inventory.none");
        drawOptionText();
    }
}
