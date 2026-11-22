package com.isolscross.run;

import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import java.util.List;

/** {@code item} and {@code skill} are null when the reward grants none. */
public record Reward(int gold, List<PotionType> potions, ItemId item, SkillId skill) {
    public Reward {
        potions = List.copyOf(potions);
    }

    public Reward(int gold, List<PotionType> potions) {
        this(gold, potions, null, null);
    }
}
