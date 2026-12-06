package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.save.SaveSlots;
import com.isolscross.save.SaveSlots.Info;

/** Saved descents: continue a slot, start a new run in an empty one, or delete one (spec §4.6). */
public final class SaveSlotsScreen extends BaseScreen {
    private final Info[] slots = new Info[SaveSlots.COUNT + 1];
    /** Slot awaiting a second "delete" selection, or 0. */
    private int pendingDelete;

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
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            int s = slot;
            slots[slot] = game.slotInfo(slot);
            addOption(label(slot), true, () -> game.openSlot(s));
        }
        for (int slot = 1; slot <= SaveSlots.COUNT; slot++) {
            if (slots[slot].status() == Info.Status.EMPTY) continue;
            int s = slot;
            int index = options().size();
            addOption(t(pendingDelete == slot ? "slots.delete.confirm" : "slots.delete", slot), true, () -> {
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
        addOption(t("back"), true, game::showMenu);
        preselect(Math.min(selected, options().size() - 1));
    }

    private String label(int slot) {
        var info = slots[slot];
        return switch (info.status()) {
            case EMPTY -> t("slots.empty", slot);
            case UNREADABLE -> t("slots.unreadable", slot);
            case RUN -> {
                var r = info.run();
                yield t("slots.run", slot, t("difficulty." + r.difficulty()), r.floor(), r.nodesCleared(), r.hp(),
                        r.maxHp());
            }
        };
    }

    @Override
    protected String bannerTitle() {
        return t("slots.title");
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        layoutMenuList(W / 2, 580, 44);
        drawMenuListShapes(s, game.fonts.body);
    }

    @Override
    protected void drawText() {
        drawMenuListText(game.fonts.body);
        textCentered(game.fonts.small, Palette.TEXT_DIM, t("slots.help"), 40);
    }
}
