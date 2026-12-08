package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.save.SaveSlots;
import com.isolscross.save.SaveSlots.Info;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.List;

/** Saved descents: continue a slot, start a new run in an empty one, or delete one (spec §4.6). */
public final class SaveSlotsScreen extends BaseScreen {
    private static final float CARD_X = 300;
    private static final float CARD_W = 680;
    private static final float CARD_H = 84;
    private static final float CARD_PITCH = 104;
    private static final float CARDS_TOP = 540;
    private static final float DELETE_X = 1004;
    private static final float DELETE_W = 160;

    private final Info[] slots = new Info[SaveSlots.COUNT + 1];
    private final List<Integer> deleteSlots = new ArrayList<>();
    /** Slot awaiting a second "delete" selection, or 0. */
    private int pendingDelete;

    @Override
    protected String backgroundName() {
        return "mainmenu";
    }

    @Override
    protected Audio.Track track() {
        return Audio.Track.MENU;
    }

    @Override
    protected boolean pausable() {
        return false;
    }

    public SaveSlotsScreen(IsolsCross game) {
        super(game);
        rebuild(0);
    }

    private void rebuild(int selected) {
        clearOptions();
        deleteSlots.clear();
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            int s = slot;
            slots[slot] = game.slotInfo(slot);
            addOption(t("slots.slot", slot), true, () -> game.openSlot(s));
        }
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            if (slots[slot].status() == Info.Status.EMPTY) continue;
            int s = slot;
            int index = options().size();
            deleteSlots.add(slot);
            addOption(t(pendingDelete == slot ? "slots.deleteShort.confirm" : "slots.deleteShort"), true, () -> {
                if (pendingDelete == s) {
                    game.deleteSave(s);
                    pendingDelete = 0;
                    rebuild(0);
                } else {
                    pendingDelete = s;
                    rebuild(index);
                }
            });
        }
        addPrimaryOption(t("back"), true, game::showMenu);
        preselect(Math.min(selected, options().size() - 1));
    }

    @Override
    protected String bannerTitle() {
        return t("slots.title");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var opts = options();
        int selected = selectedOption();
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            int idx = slot - 1;
            float cardY = CARDS_TOP - slot * CARD_H - (slot - 1) * (CARD_PITCH - CARD_H);
            opts.get(idx).bounds().set(CARD_X, cardY, CARD_W, CARD_H);
            boolean isSelected = idx == selected;
            chrome.panel(s, CARD_X, cardY, CARD_W, CARD_H, isSelected ? Palette.ACTIVE : Palette.FRAME);
            if (isSelected) {
                chrome.soulCursor(s, CARD_X - 20, cardY + CARD_H / 2, Palette.ACTIVE);
            }
        }
        for (int i = 0; i < deleteSlots.size(); i++) {
            int slot = deleteSlots.get(i);
            int optIdx = SaveSlots.COUNT + i;
            float cardY = CARDS_TOP - slot * CARD_H - (slot - 1) * (CARD_PITCH - CARD_H);
            var b = opts.get(optIdx).bounds();
            b.set(DELETE_X, cardY + (CARD_H - OPTION_PITCH) / 2, DELETE_W, OPTION_PITCH);
            if (optIdx == selected) {
                chrome.soulCursor(s, b.x + 12, b.y + b.height / 2, Palette.ACTIVE);
            }
        }
        int backIdx = opts.size() - 1;
        layoutPrimaryOption(backIdx);
        drawPrimaryOptionShape(s, backIdx);
    }

    @Override
    protected void drawText() {
        var body = game.fonts.body;
        var opts = options();
        int selected = selectedOption();
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            int idx = slot - 1;
            var b = opts.get(idx).bounds();
            boolean isSelected = idx == selected;
            var info = slots[slot];
            text(body, isSelected ? Palette.ACTIVE : Palette.TEXT, t("slots.slot", slot), b.x + 24, b.y + b.height - 16);
            switch (info.status()) {
                case EMPTY -> textFit(body, Palette.TEXT_DIM, t("slots.emptyState"), b.x + 24, b.y + 34,
                        b.width - 48, Align.left);
                case UNREADABLE -> textFit(body, Palette.WRONG, t("slots.unreadableState"), b.x + 24, b.y + 34,
                        b.width - 48, Align.left);
                case RUN -> {
                    var r = info.run();
                    String summary = t("slots.runMeta", t("difficulty." + r.difficulty()), r.floor(), r.nodesCleared());
                    textFit(body, Palette.TEXT, summary, b.x + 160, b.y + b.height - 16, b.width - 184, Align.left);
                    game.sprites.draw(game.batch, SpriteNames.ICON_HP, b.x + 160, b.y + 18, 1);
                    text(body, Palette.TEXT, t("slots.hp", r.hp(), r.maxHp()), b.x + 184, b.y + 34);
                    game.sprites.draw(game.batch, SpriteNames.ICON_GOLD, b.x + 344, b.y + 18, 1);
                    text(body, Palette.ACTIVE, t("slots.gold", r.gold()), b.x + 368, b.y + 34);
                }
            }
        }
        float cap = game.fonts.cap(body);
        for (int i = 0; i < deleteSlots.size(); i++) {
            int optIdx = SaveSlots.COUNT + i;
            var o = opts.get(optIdx);
            var b = o.bounds();
            boolean isSelected = optIdx == selected;
            var color = pendingDelete == deleteSlots.get(i) ? Palette.WRONG
                    : isSelected ? Palette.ACTIVE : Palette.TEXT_DIM;
            textFit(body, color, o.label(), b.x + 28, b.y + (b.height + cap) / 2, b.width - 32, Align.left);
        }
        drawPrimaryOptionText(opts.size() - 1);
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("slots.help"), 38);
    }
}
