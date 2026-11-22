package com.isolscross.combat;

import com.isolscross.puzzle.ActionType;

/**
 * Word output (spec §3.4), applied in this order:
 * (length × base stat + flat bonuses) × critical × (1 + intersection rate × solved crossings) × auto-complete.
 * The result is rounded down.
 */
public final class OutputCalculator {
    private OutputCalculator() {}

    /** @param intersectionBonus rate per solved crossing letter after item modifiers. */
    public static int output(Balance b, ActionType type, int length, int flatBonus, boolean critical,
                             double intersectionBonus, int solvedCrossings, boolean autoCompleted) {
        double base = switch (type) {
            case ATTACK -> b.baseAttack();
            case RECOVER -> b.baseDefense();
            case MANA -> b.manaPerLetter();
        };
        double value = length * base + flatBonus;
        value *= critical ? b.criticalMultiplier() : 1;
        value *= 1 + intersectionBonus * solvedCrossings;
        value *= autoCompleted ? b.autoCompleteMultiplier() : 1;
        return (int) Math.floor(value + 1e-9);
    }
}
