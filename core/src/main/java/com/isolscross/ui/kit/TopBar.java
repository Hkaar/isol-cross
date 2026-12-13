// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.isolscross.combat.PotionType;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemState;
import com.isolscross.run.RunState;
import com.isolscross.ui.Palette;
import com.isolscross.ui.art.SpriteNames;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import java.util.function.Function;

/** The strip across the top: HP, gold, Faith, Shield, potion/equipment/relic slots, floor and info. */
public final class TopBar {
    /** Readout values; {@code faith < 0} hides Faith. */
    public record Readout(int hp, int maxHp, int gold, int faith, int maxFaith, int shield, int floor, String info) {}

    // The body font is monospace with 16 px glyphs, so each readout gets room for its widest value.
    public static final float HP_X = 12, GOLD_X = 160, FAITH_X = 260, SHIELD_X = 376;
    public static final float HP_WIDTH = 22 + 7 * 16;
    private static final float PITCH = 40, SLOT = 36, SLOT_Y = 682, GROUP_GAP = 20;
    private static final int SLOTS_PER_GROUP = 3;
    private static final float POTION_X = 440;
    private static final float EQUIP_X = POTION_X + SLOTS_PER_GROUP * PITCH + GROUP_GAP;
    private static final float RELIC_X = EQUIP_X + SLOTS_PER_GROUP * PITCH + GROUP_GAP;
    private static final Color GHOST = new Color(1, 1, 1, Theme.GHOST_ALPHA);

    public void shapes(Ui ui, RunState run, Readout r) {
        var s = ui.game.shapes;
        s.setColor(Palette.TOPBAR);
        s.rect(0, Theme.TOP_BAR_Y, Theme.W, Theme.TOP_BAR_H);
        s.setColor(Palette.FRAME);
        s.rect(0, Theme.TOP_BAR_Y - 2, Theme.W, 2);
        s.setColor(Palette.EDGE_DARK);
        s.rect(0, Theme.TOP_BAR_Y - 4, Theme.W, 2);
        s.setColor(Palette.FRAME.r, Palette.FRAME.g, Palette.FRAME.b, 0.5f);
        s.rect(EQUIP_X - GROUP_GAP / 2 - 1, 686, 2, 28);
        s.rect(RELIC_X - GROUP_GAP / 2 - 1, 686, 2, 28);
    }

    public void text(Ui ui, RunState run, Readout r, Function<PotionType, String> potionHint,
                     Function<ItemState, String> itemTitle) {
        var body = ui.game.fonts.body;
        ui.sprite(SpriteNames.ICON_HP, HP_X, 692, 1);
        ui.text(body, Palette.TEXT, ui.t("topbar.hp", r.hp(), r.maxHp()), HP_X + 22, 708);
        ui.sprite(SpriteNames.ICON_GOLD, GOLD_X, 692, 1);
        ui.text(body, Palette.TEXT, ui.t("topbar.gold", r.gold()), GOLD_X + 22, 708);
        if (r.faith() >= 0) {
            ui.sprite(SpriteNames.ICON_FAITH, FAITH_X, 692, 1);
            ui.text(body, Palette.TEXT, ui.t("topbar.faith", r.faith(), r.maxFaith()), FAITH_X + 22, 708);
        }
        if (r.shield() > 0) {
            ui.sprite(SpriteNames.ICON_SHIELD, SHIELD_X, 692, 1);
            ui.text(body, Palette.TEXT, Integer.toString(r.shield()), SHIELD_X + 22, 708);
        }
        for (int i = 0; i < run.potions().size(); i++) {
            var type = run.potions().get(i);
            ui.sprite(SpriteNames.potion(type), POTION_X + 2 + PITCH * i, 684, 2);
            ui.hover(POTION_X + PITCH * i, SLOT_Y, SLOT, SLOT, ui.t("potion." + type),
                    ui.t("potion.desc." + type) + " " + potionHint.apply(type));
        }
        for (int i = run.potions().size(); i < run.rules().potionCarryLimit(); i++) {
            float x = POTION_X + PITCH * i;
            ui.sprite(SpriteNames.FRAME_EMPTY, x + 2, 684, 1);
            ui.sprite(SpriteNames.potion(PotionType.HEALING), x + 2, 684, 2, GHOST);
            ui.hover(x, SLOT_Y, SLOT, SLOT, ui.t("topbar.slot.potion"), ui.t("topbar.slot.empty.potion"));
        }
        int g = 0;
        for (var slot : EquipSlot.values()) {
            var item = run.equipped().get(slot);
            float x = EQUIP_X + PITCH * g++;
            if (item == null) {
                ui.sprite(SpriteNames.frame(slot), x + 2, 684, 1);
                ui.hover(x, SLOT_Y, SLOT, SLOT, ui.t("slot." + slot), ui.t("topbar.slot.empty.gear"));
                continue;
            }
            ui.sprite(SpriteNames.item(item.id()), x + 2, 684, 2);
            ui.hover(x, SLOT_Y, SLOT, SLOT, itemTitle.apply(item), ui.t("item.desc." + item.id()));
        }
        for (int i = 0; i < run.relics().size(); i++) {
            var relic = run.relics().get(i);
            ui.sprite(SpriteNames.item(relic), RELIC_X + 2 + PITCH * i, 684, 2);
            ui.hover(RELIC_X + PITCH * i, SLOT_Y, SLOT, SLOT, ui.t("item." + relic), ui.t("item.desc." + relic));
        }
        var floor = ui.t("hud.floor", r.floor());
        float floorW = ui.textWidth(body, floor);
        body.setColor(Palette.TEXT);
        body.draw(ui.game.batch, floor, 0, 708, Theme.W - 12, Align.right, false);
        if (!r.info().isEmpty()) {
            body.setColor(Palette.TEXT_DIM);
            body.draw(ui.game.batch, r.info(), 0, 708, Theme.W - 12 - floorW - Theme.SPACE_XL, Align.right, false);
        }
    }

    /** Index of the potion slot under (x, y), or -1. */
    public int potionAt(RunState run, float x, float y) {
        if (y < SLOT_Y || y > SLOT_Y + SLOT) return -1;
        for (int i = 0; i < run.potions().size(); i++) {
            if (x >= POTION_X + PITCH * i && x <= POTION_X + PITCH * i + SLOT) return i;
        }
        return -1;
    }

    /** Whether (x, y) is on an equipment or relic slot. */
    public boolean gearAt(float x, float y) {
        return y >= SLOT_Y && y <= SLOT_Y + SLOT && x >= EQUIP_X && x < RELIC_X + SLOTS_PER_GROUP * PITCH;
    }
}
