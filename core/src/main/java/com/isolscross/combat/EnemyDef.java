// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import java.util.List;

/**
 * Enemy entry from assets/data/enemies.json; {@code id} doubles as its strings-bundle key suffix.
 * HP is rolled in [hpMin, hpMax]. A Mimic has empty traits and borrows those of one enemy in
 * {@code traitsFrom}. A Floor Boss has {@code phases}; its hp/damage/interval mirror phase 1.
 */
public record EnemyDef(String id, EnemyTier tier, int hpMin, int hpMax, int damage, int interval,
                       EnemyTraits traits, List<String> traitsFrom, List<BossPhase> phases) {
    public EnemyDef {
        traitsFrom = List.copyOf(traitsFrom);
        phases = List.copyOf(phases);
    }
}
