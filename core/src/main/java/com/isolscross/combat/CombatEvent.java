// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.PuzzleEngine.Cell;
import com.isolscross.puzzle.Slot;

/** Something that happened during a move, in order; the UI turns these into messages. */
public sealed interface CombatEvent {
    /** {@code amount} is the word's output; {@code applied} is what actually changed after caps. */
    record WordCompleted(Slot slot, int amount, int applied, int crossings, boolean autoCompleted, boolean critical,
                         boolean swift) implements CombatEvent {}

    /** Pacing data for every completed word (spec §3.8), logged to the local solve log by every build. */
    record WordTimed(String puzzleId, Slot slot, double seconds, int wrongGuesses, int hints, boolean swift)
            implements CombatEvent {}

    record WordWrong(Slot slot) implements CombatEvent {}

    /** Per-letter feedback: {@code count} right-position letters of a wrong guess locked in place. */
    record LettersLocked(Slot slot, int count) implements CombatEvent {}

    /** A hint was spent on {@code slot}; {@code free} = idle assist paid for it, not a charge. */
    record HintUsed(Slot slot, boolean free, int chargesLeft) implements CombatEvent {}

    /** A first hint replaced the clue with an easier one from the bank. */
    record HintClue(Slot slot, String clue) implements CombatEvent {}

    /** A hint could not be used; nothing changed. */
    record HintFailed(Reason reason) implements CombatEvent {
        public enum Reason { NO_CHARGES, NO_TARGET }
    }

    record BrainFreeze(BrainFreezeRule.Effect effect, int amount) implements CombatEvent {}

    /** Burn tiles in a submitted word dealt {@code damage} in total. */
    record BurnTriggered(int tiles, int damage) implements CombatEvent {}

    /** A correct RECOVER word put out Burn tiles without damage. */
    record BurnNeutralized(int tiles) implements CombatEvent {}

    record BurnPlaced(Cell cell) implements CombatEvent {}

    record CellLocked(Cell cell, int moves) implements CombatEvent {}

    /** Every unsolved word was blocked by a Locked cell, so all locks opened early to avoid a dead grid. */
    record LocksReleased(int cells) implements CombatEvent {}

    record PotionDrunk(PotionType potion, int amount) implements CombatEvent {}

    /** An item granted Shield; {@code inscription} is null when it is the item's own effect. */
    record ShieldGained(ItemId item, Inscription inscription, int amount) implements CombatEvent {}

    /** An item healed {@code amount} HP (after the max-HP cap); {@code inscription} as in {@link ShieldGained}. */
    record PassiveHealed(ItemId item, Inscription inscription, int amount) implements CombatEvent {}

    /** A wrong guess that did not advance the enemy counter (Saint's Knucklebone). */
    record CounterSpared() implements CombatEvent {}

    record SkillUsed(SkillId skill, int manaSpent) implements CombatEvent {}

    /** A skill could not be used; this is not a move and nothing changed. */
    record SkillFailed(SkillId skill, Reason reason) implements CombatEvent {
        public enum Reason { NOT_OWNED, NOT_ENOUGH_MANA, NO_TARGET }
    }

    /** Reveal Letter or Cross-Slash fixed this cell to its answer letter. */
    record LetterRevealed(Cell cell) implements CombatEvent {}

    record ClueRerolled(Slot slot, String clue) implements CombatEvent {}

    /** Cross-Slash splash damage to the enemy. */
    record SplashDamage(int damage) implements CombatEvent {}

    /** The enemy hit for {@code damage}; {@code absorbed} of it went into Shield. */
    record EnemyAttack(int damage, int absorbed, int manaGained) implements CombatEvent {}

    record GridExhausted(String nextPuzzleId) implements CombatEvent {}

    /** A boss phase's HP ran out; phase {@code nextPhase} (1-based) begins on a fresh grid. */
    record PhaseCleared(int nextPhase) implements CombatEvent {}

    record Victory() implements CombatEvent {}

    record Defeat() implements CombatEvent {}
}
