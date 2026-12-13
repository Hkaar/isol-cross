// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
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
