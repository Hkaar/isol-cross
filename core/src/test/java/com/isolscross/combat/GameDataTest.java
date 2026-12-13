// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.run.SeededRng;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Parses the shipped data files, so a broken edit to them fails the build. */
class GameDataTest {
    static String asset(String name) throws Exception {
        return Files.readString(Path.of("..", "assets", "data", name));
    }

    @Test
    void shippedBalanceMatchesSpecStartingValues() throws Exception {
        var b = GameData.parseBalance(asset("balance.json"));
        assertEquals(60, b.maxHp());
        assertEquals(2, b.baseAttack());
        assertEquals(10, b.manaCap());
        assertEquals(0.25, b.actionShares().recover());
        assertEquals(3, b.burnDamage());
        assertEquals(3, b.lockedCellMoves());
        assertEquals(15, b.healingPotionHp());
        assertEquals(0.5, b.shieldDecay());
    }

    @Test
    void shippedRosterMatchesSpecFloorOneStats() throws Exception {
        var enemies = GameData.parseEnemies(asset("enemies.json"));
        assertEquals(new EnemyDef("taunting_gargoyle", EnemyTier.STANDARD, 28, 28, 6, 4,
                new EnemyTraits(List.of(new BrainFreezeRule(BrainFreezeRule.Effect.ENEMY_HEAL, 1.0, 4, 0)), 0, 0, 0),
                List.of(), List.of()), enemies.get("taunting_gargoyle"));
        var censor = enemies.get("fallen_censor");
        assertEquals(2, censor.traits().startBurns());
        assertEquals(4, censor.traits().brainFreeze().get(0).limit());
        assertEquals(3, enemies.get("heretic_scribe").traits().lockEveryAttacks());
        assertEquals(60, enemies.get("mimic").hpMax());
    }

    @Test
    void shippedBossHasThreePhasesMirroringTheFirst() throws Exception {
        var bishop = GameData.parseEnemies(asset("enemies.json")).get("the_last_bishop");
        assertEquals(EnemyTier.BOSS, bishop.tier());
        assertEquals(List.of(new BossPhase(35, 8, 3, false), new BossPhase(35, 5, 2, false),
                new BossPhase(35, 14, 4, true)), bishop.phases());
        assertEquals(List.of(35, 35, 8, 3), List.of(bishop.hpMin(), bishop.hpMax(), bishop.damage(), bishop.interval()));
        var foe = new EnemyRoster(Map.of(bishop.id(), bishop)).spawn(EnemyTier.BOSS, new SeededRng(1));
        assertTrue(foe.isBoss());
        assertEquals(bishop.phases(), foe.phases());
    }

    @Test
    void missingFieldIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> GameData.parseEnemies("{\"x\":{\"hp\":1}}"));
    }
}
