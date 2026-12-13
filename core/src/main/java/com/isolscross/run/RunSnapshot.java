// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.combat.PotionType;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemId;
import com.isolscross.items.ItemState;
import com.isolscross.items.SkillId;
import com.isolscross.map.FloorMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable copy of everything a {@link RunState} holds, for saving and resuming (spec §4.6).
 * {@code currentNode} is -1 before the first node of a floor; {@code inNode} means the current
 * node was entered but not completed. {@code equipped} maps a slot to an id in {@code equipment}.
 */
public record RunSnapshot(
        long rngState,
        DifficultyLevel difficulty,
        int floor,
        FloorMap map,
        int currentNode,
        List<Integer> visited,
        boolean inNode,
        int maxHp,
        int hp,
        int gold,
        List<PotionType> potions,
        List<ItemState> equipment,
        Map<EquipSlot, ItemId> equipped,
        List<ItemId> relics,
        List<SkillId> skills,
        int pendingBurnTiles,
        int nodesCleared,
        Score score,
        List<String> usedEncounters) {

    public RunSnapshot {
        visited = List.copyOf(visited);
        potions = List.copyOf(potions);
        equipment = List.copyOf(equipment);
        equipped = equipped.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(equipped));
        relics = List.copyOf(relics);
        skills = List.copyOf(skills);
        usedEncounters = List.copyOf(usedEncounters);
    }
}
