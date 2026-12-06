package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemState;
import com.isolscross.run.RunState;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.List;

/** Equipment, relics, and skills; click an equipment card to equip or unequip it between nodes (spec §4.2). */
public final class InventoryScreen extends BaseScreen {
    private static final Rectangle RELICS = new Rectangle(40, 316, 680, 288);
    private static final Rectangle SKILLS = new Rectangle(40, 28, 680, 276);
    private static final Rectangle EQUIP = new Rectangle(760, 96, 480, 508);
    private static final float CARD_X = 772, CARD_W = 456, CARD_H = 148, CARD_GAP = 8, CARD_TOP = 568;
    private static final float ROW_H = 76;
    private static final float WHEEL_PIXELS = 40;

    private final List<EquipSlot> cardSlots = new ArrayList<>();
    private final Rectangle emptyCard = new Rectangle();

    /** Scroll offsets in pixels, 0 at the top of each list. */
    private float relicScroll;
    private float skillScroll;

    public InventoryScreen(IsolsCross game) {
        super(game);
        rebuild();
    }

    private static float listH(Rectangle panel) {
        return panel.height - 42;
    }

    private static Rectangle cardRect(int slotOrdinal, Rectangle out) {
        return out.set(CARD_X, CARD_TOP - (slotOrdinal + 1) * CARD_H - slotOrdinal * CARD_GAP, CARD_W, CARD_H);
    }

    private static ItemState ownedInSlot(RunState run, EquipSlot slot) {
        for (var item : run.equipment()) {
            if (item.id().slot() == slot) return item;
        }
        return null;
    }

    private void rebuild() {
        clearOptions();
        cardSlots.clear();
        var run = game.run();
        var equipped = run.equipped();
        for (var slot : EquipSlot.values()) {
            var item = ownedInSlot(run, slot);
            if (item == null) continue;
            boolean on = equipped.get(slot) != null && equipped.get(slot).id() == item.id();
            var id = item.id();
            cardSlots.add(slot);
            addOption(itemTitle(item), true, () -> {
                int keep = selectedOption();
                if (on) run.unequip(slot);
                else run.equip(id);
                rebuild();
                preselect(keep);
            });
        }
        addOption(t("back"), true, game::showMap);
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
        var p = pointer();
        if (RELICS.contains(p)) {
            relicScroll = MathUtils.clamp(relicScroll + amountY * WHEEL_PIXELS, 0,
                    maxScroll(game.run().relics().size(), listH(RELICS)));
            return true;
        }
        if (SKILLS.contains(p)) {
            skillScroll = MathUtils.clamp(skillScroll + amountY * WHEEL_PIXELS, 0,
                    maxScroll(game.run().skills().size(), listH(SKILLS)));
            return true;
        }
        return false;
    }

    private static float maxScroll(int rows, float listH) {
        return Math.max(0, rows * ROW_H - listH);
    }

    private void scrollBar(ShapeRenderer s, Rectangle panel, int rows, float scroll) {
        float listH = listH(panel);
        float max = maxScroll(rows, listH);
        if (max <= 0) return;
        float thumb = listH * listH / (listH + max);
        s.setColor(Palette.EDGE_DARK);
        s.rect(panel.x + panel.width - 12, panel.y + 4, 4, listH);
        s.setColor(Palette.ACTIVE);
        s.rect(panel.x + panel.width - 12, panel.y + 4 + listH - thumb - (listH - thumb) * scroll / max, 4, thumb);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var run = game.run();
        chrome.panel(s, EQUIP.x, EQUIP.y, EQUIP.width, EQUIP.height);
        chrome.panel(s, RELICS.x, RELICS.y, RELICS.width, RELICS.height);
        chrome.panel(s, SKILLS.x, SKILLS.y, SKILLS.width, SKILLS.height);
        scrollBar(s, RELICS, run.relics().size(), relicScroll);
        scrollBar(s, SKILLS, run.skills().size(), skillScroll);
        var opts = options();
        var slots = EquipSlot.values();
        for (int i = 0; i < slots.length; i++) {
            int k = cardSlots.indexOf(slots[i]);
            if (k >= 0) {
                cardRect(i, opts.get(k).bounds());
            } else {
                var r = cardRect(i, emptyCard);
                chrome.panel(s, r.x, r.y, r.width, r.height);
            }
        }
        opts.get(cardSlots.size()).bounds().set(760, 40, 480, 40);
        drawOptionShapes(s);
    }

    private record Row(String sprite, String name, String desc) {}

    private void drawList(Rectangle panel, List<Row> rows, float scroll, String emptyKey) {
        var body = game.fonts.body;
        var small = game.fonts.small;
        float top = panel.y + panel.height - 38;
        if (rows.isEmpty()) text(small, Palette.TEXT_DIM, t(emptyKey), 56, top - 12);
        beginClip(panel.x + 4, panel.y + 4, panel.width - 20, listH(panel));
        for (int i = 0; i < rows.size(); i++) {
            float rowTop = top + scroll - i * ROW_H;
            if (rowTop < panel.y || rowTop - ROW_H > top) continue;
            var row = rows.get(i);
            game.sprites.draw(game.batch, row.sprite(), 56, rowTop - 50, 3);
            text(body, Palette.TEXT, row.name(), 116, rowTop - 8);
            textWrapped(small, Palette.TEXT_DIM, row.desc(), 116, rowTop - 32, 540);
        }
        endClip();
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var body = game.fonts.body;
        var small = game.fonts.small;
        text(body, Palette.ACTIVE, t("inventory.equipment"), 776, 592);
        var opts = options();
        var equipped = run.equipped();
        var slots = EquipSlot.values();
        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];
            int k = cardSlots.indexOf(slot);
            if (k >= 0) {
                var item = ownedInSlot(run, slot);
                var id = item.id();
                boolean on = equipped.get(slot) != null && equipped.get(slot).id() == id;
                var b = opts.get(k).bounds();
                game.batch.setColor(on ? Color.WHITE : Color.GRAY);
                game.sprites.draw(game.batch, SpriteNames.item(id), b.x + 12, b.y + b.height - 60, 3);
                game.batch.setColor(Color.WHITE);
                text(small, Palette.TEXT_DIM, t("slot." + slot), b.x + 76, b.y + b.height - 14);
                if (k < 9) text(small, Palette.ACTIVE, Integer.toString(k + 1), b.x + b.width - 20, b.y + b.height - 14);
                textFit(body, Palette.TEXT, itemTitle(item), b.x + 76, b.y + b.height - 38, b.width - 88, Align.left);
                text(small, on ? Palette.ACTIVE : Palette.TEXT_DIM,
                        t(on ? "inventory.state.equipped" : "inventory.state.unequipped"),
                        b.x + 76, b.y + b.height - 62);
                textWrapped(small, Palette.TEXT_DIM, t("item.desc." + id), b.x + 12, b.y + b.height - 78, b.width - 24);
            } else {
                var r = cardRect(i, emptyCard);
                text(small, Palette.TEXT_DIM, t("slot." + slot), r.x + 76, r.y + r.height - 14);
                text(body, Palette.TEXT_DIM, t("inventory.empty"), r.x + 76, r.y + r.height - 38);
            }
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
        var back = opts.get(cardSlots.size());
        var lb = back.bounds();
        text(body, Palette.TEXT, back.label(), lb.x + 16, lb.y + (lb.height + game.fonts.cap(body)) / 2);
        if (cardSlots.size() < 9) {
            small.setColor(Palette.TEXT_DIM);
            small.draw(game.batch, Integer.toString(cardSlots.size() + 1), lb.x,
                    lb.y + (lb.height + game.fonts.cap(small)) / 2, lb.width - 12, Align.right, false);
        }
    }
}
