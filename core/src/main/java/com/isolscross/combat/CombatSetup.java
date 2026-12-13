// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.isolscross.items.ItemRules;
import com.isolscross.items.Loadout;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.run.Difficulty;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.SeededRng;
import java.util.Set;

/**
 * Everything a fight needs. {@code cursedBurns} = extra Burn tiles on the first grid (a Trapped Chest
 * curse); {@code difficultyTiers} = clue tiers allowed on this floor (spec §4.3); {@code difficulty} sets
 * hints, Swift and idle assist (spec §4.7), timed by {@code clock}.
 */
public record CombatSetup(Balance balance, Foe foe, EncounterLibrary library, SeededRng rng, int playerHp,
                          int cursedBurns, Set<Integer> difficultyTiers, Loadout loadout, ItemRules items,
                          ClueBank clueBank, Difficulty difficulty, CombatClock clock) {
    public CombatSetup {
        difficultyTiers = Set.copyOf(difficultyTiers);
    }
}
