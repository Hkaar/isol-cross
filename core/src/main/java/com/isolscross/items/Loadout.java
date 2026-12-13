// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable snapshot of what the player carries into a combat: equipped items, relics, and skills.
 * The run owns the mutable inventory and hands combat a fresh snapshot.
 */
public record Loadout(Map<EquipSlot, ItemState> equipped, List<ItemId> relics, List<SkillId> skills) {
    public static final Loadout EMPTY = new Loadout(Map.of(), List.of(), List.of());

    public Loadout {
        equipped = equipped.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(equipped));
        relics = List.copyOf(relics);
        skills = List.copyOf(skills);
    }

    /** The equipped item with this id, or null. */
    public ItemState equippedItem(ItemId id) {
        var item = id.isRelic() ? null : equipped.get(id.slot());
        return item != null && item.id() == id ? item : null;
    }

    public boolean hasRelic(ItemId id) {
        return relics.contains(id);
    }
}
