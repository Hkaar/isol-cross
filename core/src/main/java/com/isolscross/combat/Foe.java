// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import java.util.List;

/**
 * A spawned (and floor-scaled) enemy. {@code traitSource} is the enemy whose traits apply (differs from
 * {@code id} for a Mimic). A Floor Boss has {@code phases}; its top-level hp/damage/interval mirror phase 1.
 */
public record Foe(String id, EnemyTier tier, int maxHp, int damage, int interval, EnemyTraits traits,
                  String traitSource, List<BossPhase> phases) {
    public Foe {
        phases = List.copyOf(phases);
    }

    public boolean isBoss() {
        return !phases.isEmpty();
    }
}
