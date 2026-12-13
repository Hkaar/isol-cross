// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.run.SeededRng;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EnemyRosterTest {
    static EnemyRoster shipped() throws Exception {
        return new EnemyRoster(GameData.parseEnemies(GameDataTest.asset("enemies.json")));
    }

    @Test
    void mimicRollsHpInRangeAndBorrowsAnEliteTrait() throws Exception {
        var roster = shipped();
        var sources = new HashSet<String>();
        for (long seed = 0; seed < 200; seed++) {
            var m = roster.spawn(EnemyTier.MIMIC, new SeededRng(seed));
            assertTrue(m.maxHp() >= 50 && m.maxHp() <= 60, "hp " + m.maxHp());
            assertEquals(8, m.damage());
            sources.add(m.traitSource());
        }
        assertEquals(Set.of("fallen_censor", "heretic_scribe"), sources);
    }

    @Test
    void sameSeedSpawnsTheSameEnemy() throws Exception {
        var roster = shipped();
        assertEquals(roster.spawn(EnemyTier.STANDARD, new SeededRng(5)), roster.spawn(EnemyTier.STANDARD, new SeededRng(5)));
    }

    @Test
    void everyTierHasEnemies() throws Exception {
        var roster = shipped();
        for (var tier : EnemyTier.values()) assertEquals(tier, roster.spawn(tier, new SeededRng(1)).tier());
    }
}
