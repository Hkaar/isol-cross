package com.isolscross.items;

import java.util.List;

/** An owned item with its Re-forge history. Each item can be re-forged at most {@code MAX_REFORGES} times. */
public record ItemState(ItemId id, int strengthens, List<Inscription> inscriptions) {
    public static final int MAX_REFORGES = 2;

    public ItemState {
        inscriptions = List.copyOf(inscriptions);
    }

    public static ItemState fresh(ItemId id) {
        return new ItemState(id, 0, List.of());
    }

    public int reforges() {
        return strengthens + inscriptions.size();
    }

    public boolean canReforge() {
        return !id.isRelic() && reforges() < MAX_REFORGES;
    }
}
