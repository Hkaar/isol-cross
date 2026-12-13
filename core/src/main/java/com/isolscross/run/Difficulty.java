// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.combat.BossPhase;
import com.isolscross.combat.Foe;
import java.util.ArrayList;
import java.util.Set;

/**
 * One difficulty level's values from run.json (spec §4.7, §9). Clue tiers are {@code fixedTiers} on every
 * floor when non-empty, else floor scaling read {@code floorShift} floors ahead. {@code idleSeconds} 0 turns
 * idle assist off. Enemy intervals move by {@code counterDelta} but never drop below {@code counterMin}
 * (an interval already below it is left alone).
 */
public record Difficulty(DifficultyLevel level, Set<Integer> fixedTiers, int floorShift, int hints,
                         double idleSeconds, boolean swift, int counterDelta, int counterMin,
                         double scoreMultiplier) {
    public Difficulty {
        fixedTiers = Set.copyOf(fixedTiers);
    }

    public Set<Integer> tiers(FloorScaling scaling, int floor) {
        return fixedTiers.isEmpty() ? scaling.difficultyTiers(floor + floorShift) : fixedTiers;
    }

    public int interval(int base) {
        return Math.max(Math.min(base, counterMin), base + counterDelta);
    }

    /** The foe with its counter interval (boss phases included) adjusted for this level. */
    public Foe adjust(Foe foe) {
        var phases = new ArrayList<BossPhase>(foe.phases().size());
        for (var p : foe.phases()) {
            phases.add(new BossPhase(p.hp(), p.damage(), interval(p.interval()), p.burnOnAttack()));
        }
        return new Foe(foe.id(), foe.tier(), foe.maxHp(), foe.damage(), interval(foe.interval()), foe.traits(),
                foe.traitSource(), phases);
    }

    public int finalScore(int total) {
        return (int) Math.floor(total * scoreMultiplier + 1e-9);
    }

    public boolean idleAssist() {
        return idleSeconds > 0;
    }
}
