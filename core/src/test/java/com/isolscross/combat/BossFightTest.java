// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import static com.isolscross.combat.CombatManagerTest.NO_CRITS;
import static com.isolscross.combat.CombatManagerTest.enter;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.CombatManager.Outcome;
import com.isolscross.items.Loadout;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.puzzle.Fixtures;
import com.isolscross.puzzle.PuzzleEngine.ActionShares;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A 3-phase boss with 6 HP per phase, so each Cross-Slash (6 splash) clears a phase. */
class BossFightTest {
    static final List<BossPhase> PHASES = List.of(new BossPhase(6, 3, 3, false), new BossPhase(6, 2, 2, false),
            new BossPhase(6, 1, 1, true));

    static Balance richBalance() {
        return new Balance(60, 2, 1, 0.5, 10, 10, 1, 0.5, 0.5, 2, 0.25,
                new ActionShares(0.25, 0.25), 3, 3, 15, 3, 2, 1.25, 10);
    }

    static CombatManager fight(long seed) {
        var boss = new Foe("boss", EnemyTier.BOSS, 6, 3, 3, EnemyTraits.NONE, "boss", PHASES);
        var library = Fixtures.library(Fixtures.ring("b1"), Fixtures.ring("b2"), Fixtures.ring("b3"),
                Fixtures.ring("b4"), Fixtures.square("small"));
        var loadout = new Loadout(Map.of(), List.of(), List.of(SkillId.CROSS_SLASH));
        return new CombatManager(new CombatSetup(richBalance(), boss, library, new SeededRng(seed), 60, 0, Set.of(1),
                loadout, NO_CRITS, ClueBank.EMPTY, CombatManagerTest.NORMAL, new ManualClock()));
    }

    static boolean anyRevealed(CombatManager cm) {
        var p = cm.puzzle();
        for (int r = 0; r < p.rows(); r++) for (int c = 0; c < p.cols(); c++) if (p.isRevealed(r, c)) return true;
        return false;
    }

    @Test
    void depletingAPhaseLoadsTheNextOnAFreshGrid() {
        var cm = fight(3);
        assertEquals(List.of(1, 3, 6, 3, 3), List.of(cm.phase(), cm.phaseCount(), cm.enemyMaxHp(), cm.enemyDamage(),
                cm.counter()));
        assertEquals(6, cm.puzzle().rows());
        enter(cm, "ABOUND", "XXXXXX");
        assertEquals(2, cm.counter());
        String firstGrid = cm.puzzle().encounter().puzzleId();

        var events = cm.useSkill(SkillId.CROSS_SLASH);
        assertEquals(new CombatEvent.PhaseCleared(2), events.get(events.size() - 1));
        assertTrue(events.stream().noneMatch(e -> e instanceof CombatEvent.EnemyAttack));
        assertEquals(List.of(2, 6, 6, 2, 2), List.of(cm.phase(), cm.enemyHp(), cm.enemyMaxHp(), cm.enemyDamage(),
                cm.counter()));
        assertNotEquals(firstGrid, cm.puzzle().encounter().puzzleId());
        assertEquals(6, cm.puzzle().rows());
        assertFalse(anyRevealed(cm));
        assertEquals(Outcome.ONGOING, cm.outcome());

        assertEquals(new CombatEvent.PhaseCleared(3), last(cm.useSkill(SkillId.CROSS_SLASH)));
        assertEquals(List.of(3, 1, 1), List.of(cm.phase(), cm.enemyDamage(), cm.counter()));
        assertEquals(4, cm.mana());
    }

    @Test
    void onlyTheLastPhaseBurnsOnAttack() {
        var cm = fight(3);
        enter(cm, "ABOUND", "XXXXXX");
        enter(cm, "ABOUND", "XXXXXX");
        var phaseOneAttack = enter(cm, "ABOUND", "XXXXXX");
        assertInstanceOf(CombatEvent.EnemyAttack.class, last(phaseOneAttack));
        assertEquals(0, cm.puzzle().burnCount());

        cm.useSkill(SkillId.CROSS_SLASH);
        cm.useSkill(SkillId.CROSS_SLASH);
        var events = cm.drink(PotionType.HEALING);
        int attack = events.indexOf(new CombatEvent.EnemyAttack(1, 0, 1));
        assertTrue(attack >= 0, events.toString());
        assertInstanceOf(CombatEvent.BurnPlaced.class, events.get(attack + 1));
        assertEquals(1, cm.puzzle().burnCount());
        cm.drink(PotionType.HEALING);
        assertEquals(2, cm.puzzle().burnCount());
    }

    @Test
    void victoryComesOnlyAfterTheLastPhase() {
        var cm = fight(3);
        cm.useSkill(SkillId.CROSS_SLASH);
        cm.useSkill(SkillId.CROSS_SLASH);
        assertEquals(Outcome.ONGOING, cm.outcome());
        var events = cm.useSkill(SkillId.CROSS_SLASH);
        assertInstanceOf(CombatEvent.Victory.class, last(events));
        assertTrue(events.stream().noneMatch(e -> e instanceof CombatEvent.PhaseCleared));
        assertEquals(Outcome.VICTORY, cm.outcome());
        assertEquals(3, cm.phase());
        assertEquals(EnemyTier.BOSS, cm.foe().tier());
    }

    @Test
    void eachPhaseRefreshesHintCharges() {
        var cm = fight(3);
        cm.useHint();
        cm.useHint();
        assertEquals(0, cm.hintCharges());
        assertEquals(new CombatEvent.PhaseCleared(2), last(cm.useSkill(SkillId.CROSS_SLASH)));
        assertEquals(CombatManagerTest.NORMAL.hints(), cm.hintCharges());
    }

    @Test
    void sameSeedReplaysTheBossFight() {
        assertEquals(transcript(11), transcript(11));
    }

    private static CombatEvent last(List<CombatEvent> events) {
        return events.get(events.size() - 1);
    }

    private static List<String> transcript(long seed) {
        var cm = fight(seed);
        var out = new ArrayList<String>();
        for (int i = 0; i < 3; i++) {
            out.add(cm.puzzle().encounter().puzzleId() + cm.puzzle().slots());
            out.add(cm.drink(PotionType.HEALING).toString());
            out.add(cm.useSkill(SkillId.CROSS_SLASH).toString());
        }
        return out;
    }
}
