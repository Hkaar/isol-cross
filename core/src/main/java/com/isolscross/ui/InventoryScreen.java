// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.items.ItemState;
import com.isolscross.run.RunState;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Card;
import com.isolscross.ui.kit.Panel;
import com.isolscross.ui.kit.Theme;
import java.util.ArrayList;
import java.util.List;

/** Equipment, relics, and skills; click an equipment card to equip or unequip it between nodes (spec §4.2). */
public final class InventoryScreen extends BaseScreen {
    private static final float ROW_H = 48;
    private static final float EQUIP_CARD_H = 2 * Theme.PANEL_PAD + ROW_H;
    private static final Color GHOST = new Color(1, 1, 1, Theme.GHOST_ALPHA);

    private final List<EquipSlot> cardSlots = new ArrayList<>();

    public InventoryScreen(IsolsCross game) {
        super(game);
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

    private static float rowsH(int n) {
        return n * ROW_H + Math.max(0, n - 1) * Theme.SPACE_M;
    }

    private float listH(int n) {
        return n == 0 ? ui.cap(game.fonts.body) : rowsH(n);
    }

    private Box[] columns() {
        return new Box(Theme.MARGIN, Theme.CONTENT_BOTTOM, W - 2 * Theme.MARGIN, Theme.CONTENT_TOP - Theme.CONTENT_BOTTOM)
                .columns(2, Theme.GUTTER);
    }

    private Panel relicsPanel(Box col) {
        float h = Panel.outerH(ui, listH(game.run().relics().size()), true);
        return new Panel(Box.fromTop(col.x(), col.top(), col.w(), h)).title(t("inventory.relics"));
    }

    private Panel skillsPanel(Box col) {
        float top = relicsPanel(col).box().y() - Theme.GUTTER;
        float h = Panel.outerH(ui, listH(game.run().skills().size()), true);
        return new Panel(Box.fromTop(col.x(), top, col.w(), h)).title(t("inventory.skills"));
    }

    private Panel equipPanel(Box col) {
        int n = EquipSlot.values().length;
        float h = Panel.outerH(ui, n * EQUIP_CARD_H + (n - 1) * Theme.SPACE_M, true);
        return new Panel(Box.fromTop(col.x(), col.top(), col.w(), h)).title(t("inventory.equipment"));
    }

    private Card relicCard(ItemId relic, Box row) {
        return new Card(row).pad(0).icon(SpriteNames.item(relic), 3)
                .title(t("item." + relic), Palette.TEXT, 1)
                .subtitle(t("item.desc." + relic), Palette.TEXT_DIM, null);
    }

    private Card skillCard(SkillId skill, Box row) {
        return new Card(row).pad(0).icon(SpriteNames.skill(skill), 3)
                .title(t("skill." + skill), Palette.TEXT, 1)
                .subtitle(t("skill.cost", game.itemRules.skillCost(skill)), Palette.FAITH, SpriteNames.ICON_FAITH);
    }

    /** The equipment cards in slot order; owned items also get their option bounds. */
    private Card[] equipCards(Box col) {
        var run = game.run();
        var slots = EquipSlot.values();
        var cards = new Card[slots.length];
        var content = equipPanel(col).content(ui);
        float top = content.top();
        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];
            var box = Box.fromTop(content.x(), top, content.w(), EQUIP_CARD_H);
            top -= EQUIP_CARD_H + Theme.SPACE_M;
            var item = ownedInSlot(run, slot);
            int k = cardSlots.indexOf(slot);
            if (item == null || k < 0) {
                cards[i] = new Card(box).frame(Card.Frame.BUTTON_DISABLED)
                        .icon(SpriteNames.equipSlot(slot), 3).iconTint(GHOST)
                        .title(t("slot." + slot), Palette.TEXT_DIM, 1)
                        .subtitle(t("inventory.empty"), Palette.TEXT_DIM, null);
                continue;
            }
            box.into(options().get(k).bounds());
            var equipped = run.equipped().get(slot);
            boolean on = equipped != null && equipped.id() == item.id();
            boolean active = k == selectedOption() || box.contains(pointer().x, pointer().y);
            cards[i] = new Card(box).frame(active ? Card.Frame.BUTTON_ACTIVE : Card.Frame.BUTTON)
                    .icon(SpriteNames.item(item.id()), 3).iconTint(on ? Color.WHITE : Color.GRAY)
                    .title(itemTitle(item), active ? Palette.ACTIVE : Palette.TEXT, 1)
                    .tag(t("slot." + slot), Palette.TEXT_DIM, null)
                    .subtitle(t(on ? "inventory.state.equipped" : "inventory.state.unequipped"),
                            on ? Palette.ACTIVE : Palette.TEXT_DIM, null);
        }
        return cards;
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var cols = columns();
        relicsPanel(cols[0]).shapes(ui);
        skillsPanel(cols[0]).shapes(ui);
        equipPanel(cols[1]).shapes(ui);
        for (var card : equipCards(cols[1])) card.shapes(ui);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        var body = game.fonts.body;
        var cols = columns();
        var relics = relicsPanel(cols[0]);
        relics.text(ui);
        var c = relics.content(ui);
        if (run.relics().isEmpty()) {
            ui.text(body, Palette.TEXT_DIM, t("inventory.none"), c.x(), c.top());
        }
        float top = c.top();
        for (var relic : run.relics()) {
            var row = Box.fromTop(c.x(), top, c.w(), ROW_H);
            relicCard(relic, row).text(ui);
            ui.hover(row, t("item." + relic), t("item.desc." + relic));
            top -= ROW_H + Theme.SPACE_M;
        }
        var skills = skillsPanel(cols[0]);
        skills.text(ui);
        c = skills.content(ui);
        if (run.skills().isEmpty()) {
            ui.text(body, Palette.TEXT_DIM, t("inventory.none"), c.x(), c.top());
        }
        top = c.top();
        for (var skill : run.skills()) {
            var row = Box.fromTop(c.x(), top, c.w(), ROW_H);
            skillCard(skill, row).text(ui);
            ui.hover(row, t("skill." + skill), t("skill.desc." + skill));
            top -= ROW_H + Theme.SPACE_M;
        }
        equipPanel(cols[1]).text(ui);
        var slots = EquipSlot.values();
        var cards = equipCards(cols[1]);
        for (int i = 0; i < slots.length; i++) {
            cards[i].text(ui);
            var item = ownedInSlot(run, slots[i]);
            if (item != null) ui.hover(cards[i].box(), itemTitle(item), t("item.desc." + item.id()));
        }
    }
}
