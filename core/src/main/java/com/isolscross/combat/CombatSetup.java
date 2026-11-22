package com.isolscross.combat;

import com.isolscross.items.ItemRules;
import com.isolscross.items.Loadout;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.SeededRng;
import java.util.Set;

/**
 * Everything a fight needs. {@code cursedBurns} = extra Burn tiles on the first grid (a Trapped Chest
 * curse); {@code difficultyTiers} = clue tiers allowed on this floor (spec §4.3).
 */
public record CombatSetup(Balance balance, Foe foe, EncounterLibrary library, SeededRng rng, int playerHp,
                          int cursedBurns, Set<Integer> difficultyTiers, Loadout loadout, ItemRules items,
                          ClueBank clueBank) {
    public CombatSetup {
        difficultyTiers = Set.copyOf(difficultyTiers);
    }
}
