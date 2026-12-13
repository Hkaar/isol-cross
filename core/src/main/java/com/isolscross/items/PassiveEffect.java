// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

import com.isolscross.puzzle.Slot;
import java.util.OptionalDouble;

/**
 * Behavior of one item, relic, or Inscription (AGENTS.md: passive event hooks). Combat queries the
 * modifier hooks while computing output and calls the event hooks as things happen; every hook is a no-op
 * by default.
 */
public interface PassiveEffect {
    /** Added to the word's base before any multiplier (spec §3.4). */
    default int flatBonus(Slot slot) {
        return 0;
    }

    /** Replaces the base Intersection Combo rate per solved crossing letter. */
    default OptionalDouble intersectionBonusOverride() {
        return OptionalDouble.empty();
    }

    /** Added to the Intersection Combo rate after any override. */
    default double extraIntersectionBonus() {
        return 0;
    }

    /** Replaces the share of Shield lost after each enemy attack. */
    default OptionalDouble shieldDecayOverride() {
        return OptionalDouble.empty();
    }

    /** @param priorWrongGuesses wrong guesses earlier in this combat. */
    default boolean wrongGuessAdvancesCounter(int priorWrongGuesses) {
        return true;
    }

    default void onWordComplete(CompletedWord word, PassiveTarget target) {}

    default void onWordFailed(Slot slot, PassiveTarget target) {}

    default void onLetterTyped(char letter, PassiveTarget target) {}

    /** At the start of every move, before it resolves. */
    default void onTurnStart(PassiveTarget target) {}

    /** After an enemy attack the player survived. */
    default void onEnemyAttack(int damage, PassiveTarget target) {}
}
