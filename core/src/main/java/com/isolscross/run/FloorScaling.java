// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.combat.BossPhase;
import com.isolscross.combat.EnemyTraits;
import com.isolscross.combat.Foe;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Infinite Mode floor scaling (spec §4.3, §9). Percentages grow linearly from the floor-1 value.
 * {@code difficultyTiers} has one entry per floor; floors past the end reuse the last entry.
 */
public record FloorScaling(
        double enemyHpPerFloor,
        double enemyDamagePerFloor,
        double goldPerFloor,
        List<Set<Integer>> difficultyTiers,
        int standardBurnsFromFloor,
        int standardBurns,
        int eliteHazardEveryFloors,
        int hazardCap) {

    public FloorScaling {
        if (difficultyTiers.isEmpty()) throw new IllegalArgumentException("difficulty_tiers is empty");
        difficultyTiers = difficultyTiers.stream().map(Set::copyOf).toList();
    }

    public Set<Integer> difficultyTiers(int floor) {
        checkFloor(floor);
        return difficultyTiers.get(Math.min(floor, difficultyTiers.size()) - 1);
    }

    public int hp(int base, int floor) {
        return grow(base, enemyHpPerFloor, floor);
    }

    public int damage(int base, int floor) {
        return grow(base, enemyDamagePerFloor, floor);
    }

    public int gold(int base, int floor) {
        return grow(base, goldPerFloor, floor);
    }

    /** Scales HP, damage and starting hazards from the floor-1 spawn, boss phases included. */
    public Foe scale(Foe foe, int floor) {
        checkFloor(floor);
        var phases = new ArrayList<BossPhase>(foe.phases().size());
        for (var p : foe.phases()) {
            phases.add(new BossPhase(hp(p.hp(), floor), damage(p.damage(), floor), p.interval(), p.burnOnAttack()));
        }
        return new Foe(foe.id(), foe.tier(), hp(foe.maxHp(), floor), damage(foe.damage(), floor), foe.interval(),
                hazards(foe, floor), foe.traitSource(), phases);
    }

    private EnemyTraits hazards(Foe foe, int floor) {
        var t = foe.traits();
        int burns = t.startBurns();
        int locks = t.startLocks();
        int room = Math.max(0, hazardCap - burns - locks);
        switch (foe.tier()) {
            case STANDARD -> {
                if (floor >= standardBurnsFromFloor) burns += Math.min(standardBurns, room);
            }
            case ELITE, MIMIC -> {
                int bonus = Math.min((floor - 1) / eliteHazardEveryFloors, room);
                // The bonus repeats the enemy's own hazard; a Mimic carries one borrowed Elite trait.
                if (burns > 0) burns += bonus;
                else if (locks > 0) locks += bonus;
            }
            case BOSS -> {}
        }
        if (burns == t.startBurns() && locks == t.startLocks()) return t;
        return new EnemyTraits(t.brainFreeze(), burns, locks, t.lockEveryAttacks());
    }

    /** {@code base × (1 + perFloor × (floor − 1))}, rounded half up in exact basis-point arithmetic. */
    private static int grow(int base, double perFloor, int floor) {
        checkFloor(floor);
        long bp = Math.round(perFloor * 10_000);
        long scaled = (long) base * (10_000 + bp * (floor - 1));
        return (int) Math.floorDiv(scaled + 5_000, 10_000);
    }

    private static void checkFloor(int floor) {
        if (floor < 1) throw new IllegalArgumentException("Floors start at 1: " + floor);
    }
}
