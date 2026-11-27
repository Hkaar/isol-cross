package com.isolscross.combat;

import static com.isolscross.combat.CombatManagerTest.NO_CRITS;
import static com.isolscross.combat.CombatManagerTest.slot;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.CombatEvent.SkillFailed;
import com.isolscross.items.Loadout;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Active skills on the 2×2 square grids; the player starts with 1 mana. */
class CombatSkillsTest {
    static final List<SkillId> ALL = List.of(SkillId.REVEAL_LETTER, SkillId.CLUE_REROLL, SkillId.CROSS_SLASH);

    static CombatManager fight(long seed, int enemyHp, List<SkillId> skills, ClueBank bank) {
        var foe = new Foe("test", EnemyTier.STANDARD, enemyHp, 5, 9, EnemyTraits.NONE, "test", List.of());
        return new CombatManager(new CombatSetup(CombatManagerTest.balance(), foe, CombatManagerTest.squares(),
                new SeededRng(seed), 60, 0, Set.of(1), new Loadout(Map.of(), List.of(), skills), NO_CRITS, bank,
                CombatManagerTest.NORMAL, new ManualClock()));
    }

    static int revealedCells(CombatManager cm) {
        int n = 0;
        for (int r = 0; r < 2; r++) for (int c = 0; c < 2; c++) if (cm.puzzle().isRevealed(r, c)) n++;
        return n;
    }

    @Test
    void revealLetterCostsManaAndAMove() {
        var cm = fight(1, 50, ALL, ClueBank.EMPTY);
        var events = cm.useSkill(SkillId.REVEAL_LETTER);
        assertEquals(new CombatEvent.SkillUsed(SkillId.REVEAL_LETTER, 1), events.get(0));
        var cell = ((CombatEvent.LetterRevealed) events.get(1)).cell();
        assertTrue(cm.puzzle().isRevealed(cell.row(), cell.col()));
        assertEquals(1, revealedCells(cm));
        assertEquals(0, cm.mana());
        assertEquals(8, cm.counter());
    }

    @Test
    void failedSkillIsNotAMove() {
        var cm = fight(1, 50, ALL, ClueBank.EMPTY);
        cm.useSkill(SkillId.REVEAL_LETTER);
        assertEquals(List.of(new SkillFailed(SkillId.REVEAL_LETTER, SkillFailed.Reason.NOT_ENOUGH_MANA)),
                cm.useSkill(SkillId.REVEAL_LETTER));
        assertEquals(8, cm.counter());
        assertEquals(1, revealedCells(cm));

        var unowned = fight(1, 50, List.of(SkillId.REVEAL_LETTER), ClueBank.EMPTY);
        assertEquals(List.of(new SkillFailed(SkillId.CLUE_REROLL, SkillFailed.Reason.NOT_OWNED)),
                unowned.useSkill(SkillId.CLUE_REROLL));
        assertEquals(Optional.of(SkillFailed.Reason.NOT_OWNED), unowned.skillBlocker(SkillId.CLUE_REROLL));
        assertEquals(Optional.empty(), unowned.skillBlocker(SkillId.REVEAL_LETTER));
        assertEquals(9, unowned.counter());
        assertEquals(1, unowned.mana());
    }

    @Test
    void clueRerollSwapsInTheBestNonCrossReferenceAlternate() {
        var bank = ClueBank.parse("""
                {"AB": [{"clue": "First  PAIR", "count": 9}, {"clue": "See 3-Down", "count": 5},
                        {"clue": "Alpha start", "count": 2}, {"clue": "Other", "count": 1}]}
                """);
        var cm = fight(1, 50, ALL, bank);
        var ab = slot(cm, "AB");
        cm.puzzle().selectSlot(ab);
        assertEquals(List.of(new CombatEvent.SkillUsed(SkillId.CLUE_REROLL, 1), new CombatEvent.ClueRerolled(ab, "Alpha start")),
                cm.useSkill(SkillId.CLUE_REROLL));
        assertEquals("Alpha start", cm.puzzle().clueOf(ab));
        assertEquals(0, cm.mana());
        assertEquals(8, cm.counter());
    }

    @Test
    void clueRerollWithoutAnAlternateFailsWithoutAMove() {
        var bank = ClueBank.parse("{\"AB\": [{\"clue\": \"First pair\", \"count\": 3}]}");
        var cm = fight(1, 50, ALL, bank);
        var ab = slot(cm, "AB");
        cm.puzzle().selectSlot(ab);
        assertEquals(List.of(new SkillFailed(SkillId.CLUE_REROLL, SkillFailed.Reason.NO_TARGET)),
                cm.useSkill(SkillId.CLUE_REROLL));
        assertEquals("First pair", cm.puzzle().clueOf(ab));
        assertEquals(1, cm.mana());
        assertEquals(9, cm.counter());
    }

    @Test
    void crossSlashFillsACrossingAndSplashes() {
        var cm = fight(1, 50, ALL, ClueBank.EMPTY);
        cm.drink(PotionType.MANA);
        assertEquals(4, cm.mana());
        var events = cm.useSkill(SkillId.CROSS_SLASH);
        assertEquals(new CombatEvent.SkillUsed(SkillId.CROSS_SLASH, 3), events.get(0));
        assertInstanceOf(CombatEvent.LetterRevealed.class, events.get(1));
        assertEquals(new CombatEvent.SplashDamage(6), events.get(2));
        assertEquals(44, cm.enemyHp());
        assertEquals(1, cm.mana());
        assertEquals(1, revealedCells(cm));
        assertEquals(7, cm.counter());
    }

    @Test
    void skillsWithNothingToFillFailWithoutAMove() {
        var cm = fight(1, 50, ALL, ClueBank.EMPTY);
        cm.drink(PotionType.MANA);
        var p = cm.puzzle();
        p.selectSlot(slot(cm, "AB"));
        p.type('X');
        p.type('X');
        p.selectSlot(slot(cm, "CD"));
        p.type('X');
        p.type('X');
        assertEquals(List.of(new SkillFailed(SkillId.CROSS_SLASH, SkillFailed.Reason.NO_TARGET)),
                cm.useSkill(SkillId.CROSS_SLASH));
        assertEquals(List.of(new SkillFailed(SkillId.REVEAL_LETTER, SkillFailed.Reason.NO_TARGET)),
                cm.useSkill(SkillId.REVEAL_LETTER));
        assertEquals(8, cm.counter());
        assertEquals(4, cm.mana());
    }

    @Test
    void revealPotionsThatFixWholeWordsAutoCompleteThemAsPartOfTheMove() {
        var cm = fight(1, 50, ALL, ClueBank.EMPTY);
        String firstGrid = cm.puzzle().encounter().puzzleId();
        var events = new ArrayList<CombatEvent>(cm.drink(PotionType.REVEAL));
        events.addAll(cm.drink(PotionType.REVEAL));
        var completed = events.stream().filter(e -> e instanceof CombatEvent.WordCompleted)
                .map(e -> (CombatEvent.WordCompleted) e).toList();
        assertEquals(4, completed.size());
        assertTrue(completed.stream().allMatch(CombatEvent.WordCompleted::autoCompleted));
        assertTrue(events.stream().anyMatch(e -> e instanceof CombatEvent.GridExhausted));
        assertNotEquals(firstGrid, cm.puzzle().encounter().puzzleId());
        assertEquals(7, cm.counter()); // two potions, two moves; the auto-completions are free
    }

    @Test
    void crossSlashSplashCanWin() {
        var cm = fight(1, 6, ALL, ClueBank.EMPTY);
        cm.drink(PotionType.MANA);
        var events = cm.useSkill(SkillId.CROSS_SLASH);
        assertInstanceOf(CombatEvent.Victory.class, events.get(events.size() - 1));
        assertEquals(CombatManager.Outcome.VICTORY, cm.outcome());
        assertEquals(List.of(), cm.useSkill(SkillId.REVEAL_LETTER));
    }

    @Test
    void sameSeedRevealsTheSameCell() {
        assertEquals(fight(5, 50, ALL, ClueBank.EMPTY).useSkill(SkillId.REVEAL_LETTER),
                fight(5, 50, ALL, ClueBank.EMPTY).useSkill(SkillId.REVEAL_LETTER));
    }
}
