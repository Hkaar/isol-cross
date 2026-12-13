// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static com.isolscross.puzzle.ActionType.ATTACK;
import static com.isolscross.puzzle.ActionType.MANA;
import static com.isolscross.puzzle.ActionType.RECOVER;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class OutputCalculatorTest {
    static final Balance B = CombatManagerTest.balance();
    static final double RATE = B.intersectionBonus();

    @Test
    void baseStatTimesLength() {
        assertEquals(8, OutputCalculator.output(B, ATTACK, 4, 0, false, RATE, 0, false, false));
        assertEquals(4, OutputCalculator.output(B, RECOVER, 4, 0, false, RATE, 0, false, false));
        assertEquals(2, OutputCalculator.output(B, MANA, 4, 0, false, RATE, 0, false, false));
        assertEquals(2, OutputCalculator.output(B, MANA, 5, 0, false, RATE, 0, false, false)); // 1 per 2 letters, rounded down
    }

    @Test
    void flatBonusIsAddedBeforeMultipliers() {
        // (6 × 2 + 5) × 2 × (1 + 0.25 × 2) = 51
        assertEquals(51, OutputCalculator.output(B, ATTACK, 6, 5, true, RATE, 2, false, false));
    }

    @Test
    void criticalDoubles() {
        assertEquals(16, OutputCalculator.output(B, ATTACK, 4, 0, true, RATE, 0, false, false));
    }

    @Test
    void intersectionComboAddsItsRatePerSolvedCrossing() {
        assertEquals(10, OutputCalculator.output(B, ATTACK, 4, 0, false, RATE, 1, false, false));
        assertEquals(12, OutputCalculator.output(B, ATTACK, 4, 0, false, RATE, 2, false, false));
        // 10 × 2 × (1 + 0.35 × 2) = 34
        assertEquals(34, OutputCalculator.output(B, ATTACK, 10, 0, false, 0.35, 2, false, false));
    }

    @Test
    void autoCompleteHalvesAndRoundsDown() {
        // 3 × 1 × (1 + 0.25 × 3) × 0.5 = 2.625
        assertEquals(2, OutputCalculator.output(B, RECOVER, 3, 0, false, RATE, 3, false, true));
        // 4 × 2 × (1 + 0.25 × 4) × 0.5 = 8
        assertEquals(8, OutputCalculator.output(B, ATTACK, 4, 0, false, RATE, 4, false, true));
    }

    @Test
    void swiftAddsAQuarterBeforeAutoComplete() {
        // 4 × 2 × 1.25 = 10
        assertEquals(10, OutputCalculator.output(B, ATTACK, 4, 0, false, RATE, 0, true, false));
        // 4 × 2 × 1.25 × 0.5 = 5
        assertEquals(5, OutputCalculator.output(B, ATTACK, 4, 0, false, RATE, 0, true, true));
    }
}
