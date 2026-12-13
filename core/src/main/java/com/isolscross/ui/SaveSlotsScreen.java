// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.save.SaveSlots;
import com.isolscross.save.SaveSlots.Info;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Button;
import com.isolscross.ui.kit.Card;
import com.isolscross.ui.kit.Theme;
import java.util.ArrayList;
import java.util.List;

/** Saved descents: continue a slot, start a new run in an empty one, or delete one (spec §4.6). */
public final class SaveSlotsScreen extends BaseScreen {
    private static final float CARD_W = 660;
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

    private static final float X0 = (W - (CARD_W + Theme.GUTTER + DELETE_W)) / 2;

    private Card card(int slot) {
        boolean selected = slot - 1 == selectedOption();
        var info = slots[slot];
        var card = new Card().frame(selected ? Card.Frame.BUTTON_ACTIVE : Card.Frame.BUTTON)
                .title(t("slots.slot", slot), selected ? Palette.ACTIVE : Palette.TEXT);
        switch (info.status()) {
            case EMPTY -> card.body(t("slots.emptyState"), Palette.TEXT_DIM, 0);
            case UNREADABLE -> card.body(t("slots.unreadableState"), Palette.WRONG, 0);
            case RUN -> {
                var r = info.run();
                card.body(t("slots.runMeta", t("difficulty." + r.difficulty()), r.floor(), r.nodesCleared()),
                        Palette.TEXT, 0)
                        .footer(t("slots.hp", r.hp(), r.maxHp()), Palette.TEXT, SpriteNames.ICON_HP,
                                t("slots.gold", r.gold()), Palette.ACTIVE);
            }
        }
        return card;
    }

    /** Places the slot cards, their delete buttons and the cursor; returns the cards in slot order. */
    private Card[] layoutSlots() {
        var cards = new Card[SaveSlots.COUNT + 1];
        var opts = options();
        float top = Theme.CONTENT_TOP;
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            cards[slot] = card(slot);
            float h = cards[slot].measure(ui, CARD_W);
            var box = Box.fromTop(X0, top, CARD_W, h);
            cards[slot].box(box);
            box.into(opts.get(slot - 1).bounds());
            top -= h + Theme.GUTTER;
        }
        for (int i = 0; i < deleteSlots.size(); i++) {
            var box = cards[deleteSlots.get(i)].box();
            new Box(X0 + CARD_W + Theme.GUTTER, box.cy() - Theme.BUTTON_H / 2, DELETE_W, Theme.BUTTON_H)
                    .into(opts.get(SaveSlots.COUNT + i).bounds());
        }
        return cards;
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var cards = layoutSlots();
        var opts = options();
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            cards[slot].shapes(ui);
            if (slot - 1 == selectedOption()) ui.queueCursor(X0 - 20, cards[slot].box().cy());
        }
        for (int i = 0; i < deleteSlots.size(); i++) {
            int idx = SaveSlots.COUNT + i;
            new Button(opts.get(idx), idx == selectedOption()).shapes(ui);
        }
    }

    @Override
    protected void drawText() {
        var cards = layoutSlots();
        var opts = options();
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) cards[slot].text(ui);
        for (int i = 0; i < deleteSlots.size(); i++) {
            int idx = SaveSlots.COUNT + i;
            var button = new Button(opts.get(idx), idx == selectedOption());
            if (pendingDelete == deleteSlots.get(i)) button.labelColor(Palette.WRONG);
            button.text(ui);
        }
    }
}
