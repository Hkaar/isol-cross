package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemState;
import com.isolscross.items.SkillId;
import com.isolscross.run.RunState;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.List;

/** Equipment, relics, and skills; click an equipment card to equip or unequip it between nodes (spec §4.2). */
public final class InventoryScreen extends BaseScreen {
    private static final float PANEL_TOP = 602;
    private static final float LEFT_X = 40;
    private static final float LEFT_W = 600;
    private static final float RIGHT_X = 668;
    private static final float RIGHT_W = 572;
    private static final float SECTION_GAP = 16;
    private static final float HEADER_H = 28;

    private static final float RELIC_CELL = 56;
    private static final float RELIC_GAP = 10;
    private static final int RELIC_COLS = 8;

    private static final float SKILL_GAP = 10;
    private static final float CARD_GAP = 8;
    private static final float EMPTY_SLOT_H = 44;

    private final List<EquipSlot> cardSlots = new ArrayList<>();
    private final Rectangle[] slotRects = new Rectangle[EquipSlot.values().length];
    private final float[] skillRowTops = new float[SkillId.values().length];
    private float skillsTop;

    public InventoryScreen(IsolsCross game) {
        super(game);
        for (int i = 0; i < slotRects.length; i++) slotRects[i] = new Rectangle();
        rebuild();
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
        addPrimaryOption(t("back"), true, game::showMap);
    }

    @Override
    protected String bannerTitle() {
        return t("inventory.title");
    }

    @Override
    protected String topBarInfo() {
        return t("hud.score", game.run().score().total());
    }

    private float relicsContentHeight(int count) {
        if (count == 0) return HEADER_H + 14;
        int rows = (count + RELIC_COLS - 1) / RELIC_COLS;
        return HEADER_H + rows * RELIC_CELL + (rows - 1) * RELIC_GAP;
    }

    private float skillRowHeight(SkillId skill) {
        float descW = LEFT_W - 2 * PAD - 60;
        float descH = wrappedHeight(game.fonts.small, t("skill.desc." + skill), descW);
        return Math.max(52, 26 + descH + 6);
    }

    private float skillsContentHeight(List<SkillId> skills) {
        if (skills.isEmpty()) return HEADER_H + 14;
        float h = HEADER_H;
        for (int i = 0; i < skills.size(); i++) {
            if (i > 0) h += SKILL_GAP;
            h += skillRowHeight(skills.get(i));
        }
        return h;
    }

    private float equipCardHeight(ItemState item) {
        float descW = RIGHT_W - 2 * PAD - 84;
        float descH = wrappedHeight(game.fonts.small, t("item.desc." + item.id()), descW);
        return Math.max(88, 58 + descH + 10);
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var run = game.run();

        // Relics panel sized to content
        float relicsBottom = panelForContent(s, LEFT_X, PANEL_TOP, LEFT_W, relicsContentHeight(run.relics().size()));
        float relicTopY = PANEL_TOP - PAD - HEADER_H;
        for (int i = 0; i < run.relics().size(); i++) {
            int col = i % RELIC_COLS;
            int row = i / RELIC_COLS;
            float rx = LEFT_X + PAD + col * (RELIC_CELL + RELIC_GAP);
            float ry = relicTopY - RELIC_CELL - row * (RELIC_CELL + RELIC_GAP);
            chrome.slot(s, rx, ry, RELIC_CELL, true);
        }

        // Skills panel sized to content
        skillsTop = relicsBottom - SECTION_GAP;
        panelForContent(s, LEFT_X, skillsTop, LEFT_W, skillsContentHeight(run.skills()));
        float sy = skillsTop - PAD - HEADER_H;
        for (int i = 0; i < run.skills().size(); i++) {
            skillRowTops[i] = sy;
            sy -= skillRowHeight(run.skills().get(i)) + SKILL_GAP;
        }

        // Equipment panel sized to its 3 slots (cards for owned items, compact outlines for empty slots)
        var slots = EquipSlot.values();
        float equipContentH = HEADER_H;
        for (int i = 0; i < slots.length; i++) {
            if (i > 0) equipContentH += CARD_GAP;
            var item = ownedInSlot(run, slots[i]);
            equipContentH += item != null ? equipCardHeight(item) : EMPTY_SLOT_H;
        }
        panelForContent(s, RIGHT_X, PANEL_TOP, RIGHT_W, equipContentH);

        var opts = options();
        float cardX = RIGHT_X + PAD;
        float cardW = RIGHT_W - 2 * PAD;
        float cy = PANEL_TOP - PAD - HEADER_H;
        for (int i = 0; i < slots.length; i++) {
            var item = ownedInSlot(run, slots[i]);
            int k = cardSlots.indexOf(slots[i]);
            if (item != null && k >= 0) {
                float h = equipCardHeight(item);
                var b = opts.get(k).bounds().set(cardX, cy - h, cardW, h);
                slotRects[i].set(b);
                boolean active = k == selectedOption() || b.contains(pointer());
                chrome.button(s, b, active ? Chrome.Look.HOVER : Chrome.Look.NORMAL);
                cy -= h + CARD_GAP;
            } else {
                var r = slotRects[i].set(cardX, cy - EMPTY_SLOT_H, cardW, EMPTY_SLOT_H);
                Hud.outline(s, r.x, r.y, r.width, r.height, 2, Palette.SLOT_OUTLINE);
                chrome.slotOutline(s, r.x + 10, r.y + (EMPTY_SLOT_H - 32) / 2, 32);
                cy -= EMPTY_SLOT_H + CARD_GAP;
            }
        }

        int backIndex = cardSlots.size();
        layoutPrimaryOption(backIndex);
        drawPrimaryOptionShape(s, backIndex);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var body = game.fonts.body;
        var small = game.fonts.small;

        // Relics
        text(body, Palette.ACTIVE, t("inventory.relics"), LEFT_X + PAD, PANEL_TOP - PAD);
        if (run.relics().isEmpty()) {
            text(small, Palette.TEXT_DIM, t("inventory.none"), LEFT_X + PAD, PANEL_TOP - PAD - HEADER_H - 2);
        } else {
            float relicTopY = PANEL_TOP - PAD - HEADER_H;
            for (int i = 0; i < run.relics().size(); i++) {
                var relic = run.relics().get(i);
                int col = i % RELIC_COLS;
                int row = i / RELIC_COLS;
                float rx = LEFT_X + PAD + col * (RELIC_CELL + RELIC_GAP);
                float ry = relicTopY - RELIC_CELL - row * (RELIC_CELL + RELIC_GAP);
                game.sprites.draw(game.batch, SpriteNames.item(relic), rx + 4, ry + 4, 3);
                hover(rx, ry, RELIC_CELL, RELIC_CELL, t("item." + relic), t("item.desc." + relic));
            }
        }

        // Skills
        text(body, Palette.ACTIVE, t("inventory.skills"), LEFT_X + PAD, skillsTop - PAD);
        if (run.skills().isEmpty()) {
            text(small, Palette.TEXT_DIM, t("inventory.none"), LEFT_X + PAD, skillsTop - PAD - HEADER_H - 2);
        } else {
            float textX = LEFT_X + PAD + 60;
            float textW = LEFT_W - 2 * PAD - 60;
            for (int i = 0; i < run.skills().size(); i++) {
                var skill = run.skills().get(i);
                float rowTop = skillRowTops[i];
                float rowH = skillRowHeight(skill);
                game.sprites.draw(game.batch, SpriteNames.skill(skill), LEFT_X + PAD, rowTop - (rowH + 48) / 2, 3);
                String costText = t("skill.cost", game.itemRules.skillCost(skill));
                float costW = textWidth(small, costText);
                float costX = LEFT_X + LEFT_W - PAD - costW;
                game.sprites.draw(game.batch, SpriteNames.ICON_FAITH, costX - 20, rowTop - 16, 1);
                text(small, Palette.FAITH, costText, costX, rowTop - 4);
                textFit(body, Palette.TEXT, t("skill." + skill), textX, rowTop, textW - costW - 28, Align.left);
                textWrapped(small, Palette.TEXT_DIM, t("skill.desc." + skill), textX, rowTop - 24, textW);
            }
        }

        // Equipment
        text(body, Palette.ACTIVE, t("inventory.equipment"), RIGHT_X + PAD, PANEL_TOP - PAD);
        var equipped = run.equipped();
        var slots = EquipSlot.values();
        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];
            var r = slotRects[i];
            int k = cardSlots.indexOf(slot);
            if (k >= 0) {
                var item = ownedInSlot(run, slot);
                var id = item.id();
                boolean on = equipped.get(slot) != null && equipped.get(slot).id() == id;
                boolean active = k == selectedOption() || r.contains(pointer());
                game.batch.setColor(on ? Color.WHITE : Color.GRAY);
                game.sprites.draw(game.batch, SpriteNames.item(id), r.x + 12, r.y + (r.height - 48) / 2, 3);
                game.batch.setColor(Color.WHITE);
                text(small, Palette.TEXT_DIM, t("slot." + slot), r.x + 72, r.y + r.height - 10);
                small.setColor(on ? Palette.ACTIVE : Palette.TEXT_DIM);
                small.draw(game.batch, t(on ? "inventory.state.equipped" : "inventory.state.unequipped"),
                        r.x + 72, r.y + r.height - 10, r.width - 84, Align.right, false);
                textFit(body, active ? Palette.ACTIVE : Palette.TEXT, itemTitle(item),
                        r.x + 72, r.y + r.height - 28, r.width - 84, Align.left);
                textWrapped(small, Palette.TEXT_DIM, t("item.desc." + id),
                        r.x + 72, r.y + r.height - 52, r.width - 84);
            } else {
                text(small, Palette.TEXT_DIM, t("slot." + slot), r.x + 54, r.y + r.height - 10);
                text(small, Palette.TEXT_DIM, t("inventory.empty"), r.x + 54, r.y + 18);
            }
        }

        drawPrimaryOptionText(cardSlots.size());
    }
}
