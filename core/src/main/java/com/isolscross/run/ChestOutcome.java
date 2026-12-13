// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import java.util.List;

/** Trapped Chest result (spec §4.1). Safe and trap effects are already applied when returned. */
public sealed interface ChestOutcome {
    /**
     * {@code potions} lists what was rolled; {@code dropped} of them didn't fit the pouch.
     * {@code item} or {@code skill} is the granted high-tier loot; both are null when none was found.
     */
    record Safe(int gold, List<PotionType> potions, int dropped, ItemId item, SkillId skill) implements ChestOutcome {
        public Safe {
            potions = List.copyOf(potions);
        }
    }

    record TrapWound(int hpLost) implements ChestOutcome {}

    /** Burn tiles added to the next combat's grid. */
    record TrapCurse(int burnTiles) implements ChestOutcome {}

    /** Nothing applied; the caller starts the Mimic fight and pays its reward. */
    record Mimic() implements ChestOutcome {}
}
