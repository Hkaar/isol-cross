// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.isolscross.combat.BossPhase;
import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.EnemyTraits;
import com.isolscross.combat.Foe;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class FloorScalingTest {
    static FloorScaling scaling;

    @BeforeAll
    static void load() throws Exception {
        scaling = RunStateTest.loadRules().scaling();
    }

    static Foe foe(EnemyTier tier, int hp, int damage, int burns, int locks) {
        return new Foe("x", tier, hp, damage, 3, new EnemyTraits(List.of(), burns, locks, 0), "x", List.of());
    }

    @Test
    void enemyStatsGrowLinearlyFromFloorOne() {
        assertEquals(25, scaling.hp(25, 1));
        assertEquals(40, scaling.hp(25, 5));
        assertEquals(35, scaling.hp(22, 5));
        assertEquals(80, scaling.hp(50, 5));
        assertEquals(33, scaling.hp(25, 3));
        assertEquals(5, scaling.damage(5, 1));
        assertEquals(7, scaling.damage(5, 5));
        assertEquals(6, scaling.damage(5, 2));
        assertEquals(10, scaling.damage(7, 5));
        assertEquals(60, scaling.gold(50, 3));
        assertEquals(22, scaling.gold(20, 2));
        assertThrows(IllegalArgumentException.class, () -> scaling.hp(25, 0));
    }

    @Test
    void scaleAppliesToFoeAndBossPhases() {
        var boss = new Foe("last_bishop", EnemyTier.BOSS, 35, 8, 3, EnemyTraits.NONE, "last_bishop",
                List.of(new BossPhase(35, 8, 3, false), new BossPhase(35, 5, 2, false),
                        new BossPhase(35, 14, 4, true)));
        var scaled = scaling.scale(boss, 5);
        assertEquals(56, scaled.maxHp());
        assertEquals(11, scaled.damage());
        assertEquals(3, scaled.interval());
        assertEquals(List.of(new BossPhase(56, 11, 3, false), new BossPhase(56, 7, 2, false),
                new BossPhase(56, 20, 4, true)), scaled.phases());
        assertSame(boss.traits(), scaled.traits());
        assertEquals(boss, scaling.scale(boss, 1));
    }

    @Test
    void difficultyTiersByFloor() {
        assertEquals(Set.of(1), scaling.difficultyTiers(1));
        assertEquals(Set.of(1, 2), scaling.difficultyTiers(2));
        assertEquals(Set.of(2, 3), scaling.difficultyTiers(3));
        assertEquals(Set.of(3, 4), scaling.difficultyTiers(4));
        assertEquals(Set.of(3, 4), scaling.difficultyTiers(12));
    }

    @Test
    void standardEnemiesGainOneBurnFromFloorTwo() {
        var std = foe(EnemyTier.STANDARD, 22, 5, 0, 0);
        assertEquals(0, scaling.scale(std, 1).traits().startBurns());
        assertEquals(1, scaling.scale(std, 2).traits().startBurns());
        assertEquals(1, scaling.scale(std, 9).traits().startBurns());
        assertEquals(0, scaling.scale(std, 9).traits().startLocks());
    }

    @Test
    void eliteHazardsGrowEveryTwoFloorsUpToTheCap() {
        var censor = foe(EnemyTier.ELITE, 50, 7, 2, 0);
        int[] burns = {2, 2, 3, 3, 4, 4, 4};
        for (int floor = 1; floor <= burns.length; floor++) {
            var t = scaling.scale(censor, floor).traits();
            assertEquals(burns[floor - 1], t.startBurns(), "floor " + floor);
            assertEquals(0, t.startLocks());
        }
        var scribe = foe(EnemyTier.ELITE, 45, 7, 0, 2);
        assertEquals(3, scaling.scale(scribe, 3).traits().startLocks());
        assertEquals(4, scaling.scale(scribe, 11).traits().startLocks());
        assertEquals(0, scaling.scale(scribe, 11).traits().startBurns());
        var mimic = foe(EnemyTier.MIMIC, 55, 8, 2, 0);
        assertEquals(3, scaling.scale(mimic, 4).traits().startBurns());
        var full = foe(EnemyTier.ELITE, 50, 7, 3, 1);
        assertEquals(3, scaling.scale(full, 9).traits().startBurns());
    }
}
