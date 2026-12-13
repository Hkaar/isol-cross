// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.BossPhase;
import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.EnemyTraits;
import com.isolscross.combat.Foe;
import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.map.NodeType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RunStateTest {
    static RunRules rules;

    @BeforeAll
    static void load() throws Exception {
        rules = loadRules();
    }

    static RunRules loadRules() throws Exception {
        return RunRules.parse(Files.readString(Path.of("..", "assets", "data", "run.json")));
    }

    static RunState run(long seed) {
        return new RunState(seed, rules, 60, DifficultyLevel.NORMAL);
    }

    /** Walks first choices through the floor, completing every node, and enters the boss. */
    static void walkToBoss(RunState r) {
        while (r.current() == null || r.current().type() != NodeType.BOSS) {
            if (r.inNode()) r.completeNode();
            r.enter(r.choices().get(0));
        }
    }

    @Test
    void shippedRulesMatchSpec() {
        assertEquals(3, rules.potionCarryLimit());
        assertEquals(new RunRules.ShopRules(3, 20, 1, new RunRules.Range(60, 90), 1, new RunRules.Range(100, 140),
                1, 80), rules.shop());
        assertEquals(0.4, rules.campfireRestFraction());
        assertEquals(new RunRules.Range(15, 25), rules.standardGold());
        assertEquals(new RunRules.Range(40, 60), rules.eliteGold());
        assertEquals(new RunRules.Range(60, 90), rules.mimicGold());
        assertEquals(new RunRules.Range(50, 80), rules.chestSafeGold());
        assertEquals(0.5, rules.chestSafeWeight());
        assertEquals(0.3, rules.chestTrapWeight());
        assertEquals(0.2, rules.chestMimicWeight());
        assertEquals(0.5, rules.chestSafeItemChance());
        assertEquals(0.5, rules.dropRelicChance());
        assertEquals(0.15, rules.trapHpFraction());
        assertEquals(2, rules.trapBurnTiles());
        assertEquals(new RunRules.Range(3, 4), rules.map().paths());
        assertEquals(2, rules.map().eliteMinIndex());
        assertEquals(new RunRules.ScoreRules(1, 25, 75, 500), rules.score());
        assertEquals(0.15, rules.scaling().enemyHpPerFloor());
        assertEquals(0.10, rules.scaling().enemyDamagePerFloor());
        assertEquals(0.10, rules.scaling().goldPerFloor());
        assertEquals(4, rules.scaling().hazardCap());
    }

    @Test
    void missingFieldIsRejected() {
        var e = assertThrows(IllegalArgumentException.class, () -> RunRules.parse("{\"map\":{}}"));
        assertTrue(e.getMessage().startsWith("Data JSON missing field: "));
    }

    @Test
    void startingLoadoutIsEmpty() {
        var r = run(1);
        assertEquals(1, r.floor());
        assertEquals(60, r.hp());
        assertEquals(0, r.gold());
        assertTrue(r.potions().isEmpty());
        assertTrue(r.equipment().isEmpty());
        assertTrue(r.equipped().isEmpty());
        assertTrue(r.relics().isEmpty());
        assertTrue(r.skills().isEmpty());
        assertEquals(Score.ZERO, r.score());
        assertEquals(List.of(ItemId.values()), r.unownedItems());
        assertEquals(List.of(SkillId.values()), r.unownedSkills());
    }

    @Test
    void navigationFollowsTheMap() {
        var r = run(7);
        assertNull(r.current());
        assertFalse(r.inNode());
        assertEquals(r.map().starts(), r.choices());
        assertThrows(IllegalArgumentException.class, () -> r.enter(r.map().boss()));
        assertThrows(IllegalStateException.class, r::completeNode);
        r.enter(r.choices().get(0));
        assertTrue(r.inNode());
        assertThrows(IllegalStateException.class, () -> r.enter(r.choices().get(0)));
        walkToBoss(r);
        r.completeNode();
        assertTrue(r.visited().size() >= 6 && r.visited().size() <= 8);
        assertEquals(r.visited().size(), r.nodesCleared());
        assertTrue(r.choices().isEmpty());
    }

    @Test
    void advanceFloorKeepsEverythingButTheMap() {
        var r = run(11);
        r.chooseStartingSkill(SkillId.CROSS_SLASH);
        r.grant(ItemId.VOWEL_STONE);
        r.addPotion(PotionType.MANA);
        r.applyReward(new Reward(33, List.of()));
        assertThrows(IllegalStateException.class, r::advanceFloor);
        walkToBoss(r);
        assertThrows(IllegalStateException.class, r::advanceFloor);
        r.completeNode();
        r.setHp(17);
        var oldMap = r.map();
        int cleared = r.nodesCleared();
        r.advanceFloor();
        assertEquals(2, r.floor());
        assertNotEquals(oldMap, r.map());
        assertNull(r.current());
        assertTrue(r.visited().isEmpty());
        assertEquals(r.map().starts(), r.choices());
        assertEquals(17, r.hp());
        assertEquals(33, r.gold());
        assertEquals(List.of(PotionType.MANA), r.potions());
        assertEquals(List.of(ItemId.VOWEL_STONE), r.relics());
        assertEquals(List.of(SkillId.CROSS_SLASH), r.skills());
        assertEquals(cleared, r.nodesCleared());
        assertEquals(Set.of(1, 2), r.difficultyTiers());
        assertThrows(IllegalStateException.class, () -> r.chooseStartingSkill(SkillId.CLUE_REROLL));
    }

    @Test
    void scoreUsesTheDepthMultiplier() {
        var r = run(2);
        r.recordWordSolved(5);
        r.recordDefeat(EnemyTier.STANDARD);
        r.recordDefeat(EnemyTier.MIMIC);
        walkToBoss(r);
        r.recordDefeat(EnemyTier.BOSS);
        r.completeNode();
        r.advanceFloor();
        r.recordWordSolved(4);
        r.recordDefeat(EnemyTier.ELITE);
        walkToBoss(r);
        r.recordDefeat(EnemyTier.BOSS);
        assertEquals(new Score(5 + 8, 25 + 75 + 150, 500 + 1000), r.score());
        assertEquals(1763, r.score().total());
    }

    @Test
    void hpIsClamped() {
        var r = run(1);
        r.setHp(500);
        assertEquals(60, r.hp());
        r.setHp(-5);
        assertEquals(0, r.hp());
    }

    @Test
    void carryLimitIsEnforced() {
        var r = run(1);
        for (int i = 0; i < 3; i++) assertTrue(r.addPotion(PotionType.HEALING));
        assertFalse(r.addPotion(PotionType.MANA));
        assertEquals(3, r.potions().size());
        assertEquals(2, r.applyReward(new Reward(10, List.of(PotionType.MANA, PotionType.REVEAL))));
        assertEquals(10, r.gold());
        assertEquals(3, r.potions().size());
        r.removePotion(0);
        assertEquals(0, r.applyReward(new Reward(0, List.of(PotionType.REVEAL))));
        assertEquals(PotionType.REVEAL, r.potions().get(2));
    }

    @Test
    void healingPotionDrinksOutsideCombat() {
        var r = run(1);
        r.setHp(50);
        assertTrue(r.addPotion(PotionType.MANA));
        assertTrue(r.addPotion(PotionType.HEALING));
        assertFalse(r.drinkHealingPotion(0, 15));
        assertTrue(r.drinkHealingPotion(1, 15));
        assertEquals(60, r.hp());
        assertEquals(List.of(PotionType.MANA), r.potions());
        assertTrue(r.addPotion(PotionType.HEALING));
        assertFalse(r.drinkHealingPotion(1, 15));
        assertEquals(2, r.potions().size());
    }

    @Test
    void rewardGoldStaysInRange() {
        var r = run(3);
        for (int i = 0; i < 2000; i++) {
            var std = r.rollCombatReward(NodeType.COMBAT, false);
            assertTrue(rules.standardGold().contains(std.gold()));
            assertTrue(std.potions().size() <= 1);
            assertNull(std.item());
            assertNull(std.skill());
            var elite = r.rollCombatReward(NodeType.ELITE, false);
            assertTrue(rules.eliteGold().contains(elite.gold()));
            assertEquals(1, elite.potions().size());
            var mimic = r.rollCombatReward(NodeType.CHEST, true);
            assertTrue(rules.mimicGold().contains(mimic.gold()));
            assertEquals(1, mimic.potions().size());
        }
        assertThrows(IllegalArgumentException.class, () -> r.rollCombatReward(NodeType.SHOP, false));
    }

    @Test
    void goldRewardsScaleWithFloor() {
        var r = run(4);
        walkToBoss(r);
        r.completeNode();
        r.advanceFloor();
        walkToBoss(r);
        r.completeNode();
        r.advanceFloor();
        assertEquals(3, r.floor());
        for (int i = 0; i < 500; i++) {
            int gold = r.rollCombatReward(NodeType.COMBAT, false).gold();
            assertTrue(gold >= 18 && gold <= 30, "floor 3 standard gold " + gold);
            int elite = r.rollCombatReward(NodeType.ELITE, false).gold();
            assertTrue(elite >= 48 && elite <= 72, "floor 3 elite gold " + elite);
        }
    }

    @Test
    void restIsCappedAtMax() {
        var r = run(1);
        r.setHp(10);
        assertEquals(24, r.rest());
        assertEquals(34, r.hp());
        r.setHp(50);
        assertEquals(10, r.rest());
        assertEquals(60, r.hp());
        assertEquals(0, r.rest());
    }

    @Test
    void chestOutcomesMatchWeightsAndTrapsNeverKill() {
        int safe = 0, wound = 0, curse = 0, mimic = 0, loot = 0;
        int n = 4000;
        for (long seed = 0; seed < n; seed++) {
            var r = run(seed);
            r.setHp(1 + (int) (seed % 12));
            int hpBefore = r.hp();
            switch (r.openChest()) {
                case ChestOutcome.Safe s -> {
                    safe++;
                    assertTrue(rules.chestSafeGold().contains(s.gold()));
                    assertEquals(s.gold(), r.gold());
                    assertEquals(1, r.potions().size());
                    assertNull(s.skill());
                    if (s.item() != null) {
                        loot++;
                        assertTrue(r.owns(s.item()));
                    } else {
                        assertTrue(r.unownedItems().size() == ItemId.values().length);
                    }
                }
                case ChestOutcome.TrapWound w -> {
                    wound++;
                    assertTrue(r.hp() >= 1);
                    assertEquals(hpBefore - w.hpLost(), r.hp());
                    assertEquals(Math.min(9, hpBefore - 1), w.hpLost());
                }
                case ChestOutcome.TrapCurse c -> {
                    curse++;
                    assertEquals(2, c.burnTiles());
                    assertEquals(2, r.takePendingBurnTiles());
                    assertEquals(0, r.takePendingBurnTiles());
                }
                case ChestOutcome.Mimic m -> {
                    mimic++;
                    assertEquals(hpBefore, r.hp());
                    assertEquals(0, r.gold());
                }
            }
        }
        assertEquals(0.5, safe / (double) n, 0.04);
        assertEquals(0.3, (wound + curse) / (double) n, 0.04);
        assertEquals(0.2, mimic / (double) n, 0.04);
        assertEquals(0.5, wound / (double) (wound + curse), 0.06);
        assertEquals(0.5, loot / (double) safe, 0.06);
    }

    @Test
    void difficultyShiftsClueTiers() {
        var scaling = rules.scaling();
        assertEquals(Set.of(1), rules.difficulty(DifficultyLevel.VERY_EASY).tiers(scaling, 4));
        assertEquals(Set.of(1, 2), rules.difficulty(DifficultyLevel.EASY).tiers(scaling, 9));
        assertEquals(scaling.difficultyTiers(3), rules.difficulty(DifficultyLevel.NORMAL).tiers(scaling, 3));
        assertEquals(scaling.difficultyTiers(2), new RunState(1, rules, 60, DifficultyLevel.HARD).difficultyTiers());
        assertEquals(scaling.difficultyTiers(3), new RunState(1, rules, 60, DifficultyLevel.VERY_HARD).difficultyTiers());
    }

    @Test
    void difficultyAdjustsEnemyIntervalsWithAFloor() {
        var saint = rules.difficulty(DifficultyLevel.VERY_HARD);
        assertEquals(2, saint.interval(3));
        assertEquals(2, saint.interval(2));
        assertEquals(1, saint.interval(1));
        assertEquals(4, rules.difficulty(DifficultyLevel.VERY_EASY).interval(3));
        assertEquals(3, rules.difficulty(DifficultyLevel.NORMAL).interval(3));

        var boss = new Foe("boss", EnemyTier.BOSS, 6, 3, 3, EnemyTraits.NONE, "boss",
                List.of(new BossPhase(6, 3, 3, false), new BossPhase(6, 2, 2, false)));
        var scaled = new RunState(1, rules, 60, DifficultyLevel.VERY_EASY).scale(boss);
        assertEquals(4, scaled.interval());
        assertEquals(List.of(4, 3), scaled.phases().stream().map(BossPhase::interval).toList());
        assertEquals(boss.maxHp(), scaled.maxHp()); // floor 1: HP unscaled
    }

    @Test
    void finalScoreAppliesTheDifficultyMultiplier() {
        assertEquals(50, rules.difficulty(DifficultyLevel.VERY_EASY).finalScore(101));
        assertEquals(151, rules.difficulty(DifficultyLevel.VERY_HARD).finalScore(101));
        var r = run(1);
        r.recordDefeat(EnemyTier.STANDARD);
        assertEquals(r.score().total(), r.finalScore());
    }
}
