package com.isolscross.combat;

import java.util.List;

/**
 * Hazard behavior (spec §4.5): Brain Freeze rules, hazards placed on every new grid, and a Locked cell
 * after every {@code lockEveryAttacks}-th attack (0 = never).
 */
public record EnemyTraits(List<BrainFreezeRule> brainFreeze, int startBurns, int startLocks, int lockEveryAttacks) {
    public static final EnemyTraits NONE = new EnemyTraits(List.of(), 0, 0, 0);
}
