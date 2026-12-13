// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.isolscross.puzzle.PuzzleEngine.ActionShares;

/** Tunable values from assets/data/balance.json (spec §9). */
public record Balance(
        int maxHp,
        double baseAttack,
        double baseDefense,
        double manaPerLetter,
        int startingMana,
        int manaCap,
        int manaPerEnemyHit,
        double shieldDecay,
        double autoCompleteMultiplier,
        double criticalMultiplier,
        double intersectionBonus,
        ActionShares actionShares,
        int burnDamage,
        int lockedCellMoves,
        int healingPotionHp,
        int manaPotion,
        int revealPotionCells,
        double swiftMultiplier,
        double swiftWindowSeconds) {}
