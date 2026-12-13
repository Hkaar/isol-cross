// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.combat.PotionType;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.ItemState;
import com.isolscross.items.SkillId;
import com.isolscross.map.NodeType;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class InventoryTest {
    static RunRules rules;

    @BeforeAll
    static void load() throws Exception {
        rules = RunStateTest.loadRules();
    }

    static RunState run(long seed) {
        return new RunState(seed, rules, 60, DifficultyLevel.NORMAL);
    }

    @Test
    void grantEquipUnequipAndOwnership() {
        var r = run(1);
        r.grant(ItemId.THESAURUS_BLADE);
        r.grant(ItemId.CRACKED_CENSER);
        assertEquals(List.of(ItemState.fresh(ItemId.THESAURUS_BLADE)), r.equipment());
        assertEquals(Map.of(EquipSlot.WEAPON, ItemState.fresh(ItemId.THESAURUS_BLADE)), r.equipped());
        assertEquals(List.of(ItemId.CRACKED_CENSER), r.relics());
        assertTrue(r.owns(ItemId.THESAURUS_BLADE));
        assertFalse(r.unownedItems().contains(ItemId.CRACKED_CENSER));
        assertEquals(4, r.unownedItems().size());
        assertThrows(IllegalStateException.class, () -> r.grant(ItemId.THESAURUS_BLADE));
        assertThrows(IllegalStateException.class, () -> r.grant(ItemId.CRACKED_CENSER));

        r.unequip(EquipSlot.WEAPON);
        assertTrue(r.equipped().isEmpty());
        assertTrue(r.owns(ItemId.THESAURUS_BLADE));
        assertTrue(r.loadout().equipped().isEmpty());
        r.equip(ItemId.THESAURUS_BLADE);
        assertNotNull(r.loadout().equippedItem(ItemId.THESAURUS_BLADE));
        assertTrue(r.loadout().hasRelic(ItemId.CRACKED_CENSER));
        assertThrows(IllegalArgumentException.class, () -> r.equip(ItemId.PENITENTS_MANTLE));
        assertThrows(IllegalArgumentException.class, () -> r.equip(ItemId.CRACKED_CENSER));

        r.unequip(EquipSlot.ARMOR);
        r.grant(ItemId.PENITENTS_MANTLE);
        assertEquals(ItemId.PENITENTS_MANTLE, r.equipped().get(EquipSlot.ARMOR).id());
    }

    @Test
    void startingSkillIsChosenOnce() {
        var r = run(1);
        r.chooseStartingSkill(SkillId.CLUE_REROLL);
        assertEquals(List.of(SkillId.CLUE_REROLL), r.skills());
        assertEquals(List.of(SkillId.CLUE_REROLL), r.loadout().skills());
        assertThrows(IllegalStateException.class, () -> r.chooseStartingSkill(SkillId.CROSS_SLASH));
        var late = run(1);
        late.enter(late.choices().get(0));
        assertThrows(IllegalStateException.class, () -> late.chooseStartingSkill(SkillId.CROSS_SLASH));
    }

    @Test
    void reforgeIsLimitedToTwiceOnEquippedEquipment() {
        var r = run(5);
        assertFalse(r.canReforge(EquipSlot.WEAPON));
        assertThrows(IllegalStateException.class, () -> r.strengthen(EquipSlot.WEAPON));
        r.grant(ItemId.THESAURUS_BLADE);
        assertTrue(r.canReforge(EquipSlot.WEAPON));
        assertEquals(1, r.strengthen(EquipSlot.WEAPON).strengthens());
        var inscribed = r.inscribe(EquipSlot.WEAPON);
        assertEquals(1, inscribed.strengthens());
        assertEquals(1, inscribed.inscriptions().size());
        assertEquals(inscribed, r.equipped().get(EquipSlot.WEAPON));
        assertEquals(List.of(inscribed), r.equipment());
        assertFalse(r.canReforge(EquipSlot.WEAPON));
        assertThrows(IllegalStateException.class, () -> r.strengthen(EquipSlot.WEAPON));
        assertThrows(IllegalStateException.class, () -> r.inscribe(EquipSlot.WEAPON));

        r.grant(ItemId.ROSARY_OF_CROSSINGS);
        r.unequip(EquipSlot.ACCESSORY);
        assertFalse(r.canReforge(EquipSlot.ACCESSORY));
        assertThrows(IllegalStateException.class, () -> r.strengthen(EquipSlot.ACCESSORY));
        r.equip(ItemId.ROSARY_OF_CROSSINGS);
        r.strengthen(EquipSlot.ACCESSORY);
        assertEquals(2, r.strengthen(EquipSlot.ACCESSORY).strengthens());
    }

    @Test
    void inscribeNeverDuplicates() {
        for (long seed = 0; seed < 300; seed++) {
            var r = run(seed);
            r.grant(ItemId.PENITENTS_MANTLE);
            r.inscribe(EquipSlot.ARMOR);
            var item = r.inscribe(EquipSlot.ARMOR);
            assertEquals(2, item.inscriptions().size());
            assertEquals(2, new HashSet<>(item.inscriptions()).size(), "seed " + seed);
        }
    }

    @Test
    void inscriptionsCoverThePool() {
        var seen = new HashSet<Inscription>();
        for (long seed = 0; seed < 200; seed++) {
            var r = run(seed);
            r.grant(ItemId.THESAURUS_BLADE);
            seen.addAll(r.inscribe(EquipSlot.WEAPON).inscriptions());
        }
        assertEquals(Inscription.values().length, seen.size());
    }

    @Test
    void prayLearnsUnownedSkillsUntilExhausted() {
        var r = run(9);
        r.chooseStartingSkill(SkillId.REVEAL_LETTER);
        assertTrue(r.canPray());
        var first = r.pray().orElseThrow();
        var second = r.pray().orElseThrow();
        assertFalse(first == SkillId.REVEAL_LETTER || second == SkillId.REVEAL_LETTER || first == second);
        assertEquals(3, r.skills().size());
        assertFalse(r.canPray());
        assertEquals(Optional.empty(), r.pray());
        assertEquals(3, r.skills().size());
    }

    @Test
    void shopOffersOnlyUnownedItemsAndSkills() {
        for (long seed = 0; seed < 300; seed++) {
            var r = run(seed);
            var owned = ItemId.values()[(int) (seed % 6)];
            r.grant(owned);
            r.chooseStartingSkill(SkillId.values()[(int) (seed % 3)]);
            var stock = r.rollShopStock();
            int potions = 0, equipment = 0, relics = 0, skills = 0;
            for (var offer : stock) {
                switch (offer) {
                    case ShopOffer.Potion p -> {
                        potions++;
                        assertEquals(20, p.price());
                    }
                    case ShopOffer.Item i -> {
                        assertFalse(r.owns(i.item()));
                        if (i.item().isRelic()) {
                            relics++;
                            assertTrue(rules.shop().relicPrice().contains(i.price()));
                        } else {
                            equipment++;
                            assertTrue(rules.shop().equipmentPrice().contains(i.price()));
                        }
                    }
                    case ShopOffer.Skill s -> {
                        skills++;
                        assertFalse(r.hasSkill(s.skill()));
                        assertEquals(80, s.price());
                    }
                }
            }
            assertEquals(3, potions);
            assertEquals(1, equipment);
            assertEquals(1, relics);
            assertEquals(1, skills);
        }
    }

    @Test
    void shopStopsOfferingOnceEverythingIsOwned() {
        var r = run(2);
        for (var id : ItemId.values()) r.grant(id);
        for (var s : SkillId.values()) r.learn(s);
        var stock = r.rollShopStock();
        assertEquals(3, stock.size());
        assertTrue(stock.stream().allMatch(o -> o instanceof ShopOffer.Potion));
    }

    @Test
    void buyingChecksGoldPouchAndOwnership() {
        var r = run(5);
        var stock = r.rollShopStock();
        var potion = stock.get(0);
        var item = stock.stream().filter(o -> o instanceof ShopOffer.Item).findFirst().orElseThrow();
        var skill = (ShopOffer.Skill) stock.stream().filter(o -> o instanceof ShopOffer.Skill).findFirst()
                .orElseThrow();
        assertFalse(r.buy(potion));
        r.applyReward(new Reward(500, List.of()));
        assertTrue(r.buy(potion));
        assertEquals(480, r.gold());
        assertTrue(r.buy(item));
        assertTrue(r.owns(((ShopOffer.Item) item).item()));
        assertFalse(r.buy(item));
        assertTrue(r.buy(skill));
        assertTrue(r.hasSkill(skill.skill()));
        assertFalse(r.buy(skill));
        assertEquals(480 - item.price() - 80, r.gold());
        r.addPotion(PotionType.MANA);
        r.addPotion(PotionType.MANA);
        int gold = r.gold();
        assertFalse(r.buy(stock.get(1)));
        assertEquals(gold, r.gold());
    }

    @Test
    void eliteAndMimicAlwaysDropAnUnownedItem() {
        int relics = 0, total = 0;
        for (long seed = 0; seed < 400; seed++) {
            var r = run(seed);
            int owned = (int) (seed % 6);
            for (int i = 0; i < owned; i++) r.grant(ItemId.values()[(int) ((seed + i) % 6)]);
            for (boolean mimic : new boolean[] {false, true}) {
                var reward = r.rollCombatReward(NodeType.ELITE, mimic);
                assertNotNull(reward.item(), "seed " + seed);
                assertNull(reward.skill());
                assertFalse(r.owns(reward.item()));
                if (owned == 0) {
                    total++;
                    if (reward.item().isRelic()) relics++;
                }
            }
            var reward = r.rollCombatReward(NodeType.ELITE, false);
            r.applyReward(reward);
            assertTrue(r.owns(reward.item()));
        }
        assertEquals(0.5, relics / (double) total, 0.12);
    }

    @Test
    void dropFallsBackToSkillsThenNothing() {
        var r = run(3);
        for (var id : ItemId.values()) r.grant(id);
        r.chooseStartingSkill(SkillId.CROSS_SLASH);
        var reward = r.rollCombatReward(NodeType.ELITE, false);
        assertNull(reward.item());
        assertNotNull(reward.skill());
        assertFalse(r.hasSkill(reward.skill()));
        r.applyReward(reward);
        r.applyReward(r.rollCombatReward(NodeType.ELITE, true));
        assertEquals(3, r.skills().size());
        var none = r.rollCombatReward(NodeType.ELITE, false);
        assertNull(none.item());
        assertNull(none.skill());
    }

    @Test
    void lootIsDeterministic() {
        var a = run(77);
        var b = run(77);
        for (var r : List.of(a, b)) {
            r.chooseStartingSkill(SkillId.REVEAL_LETTER);
            r.grant(ItemId.THESAURUS_BLADE);
        }
        for (int i = 0; i < 5; i++) {
            assertEquals(a.rollShopStock(), b.rollShopStock());
            assertEquals(a.rollCombatReward(NodeType.ELITE, false), b.rollCombatReward(NodeType.ELITE, false));
            assertEquals(a.rollCombatReward(NodeType.CHEST, true), b.rollCombatReward(NodeType.CHEST, true));
            assertEquals(a.openChest(), b.openChest());
        }
        assertEquals(a.inscribe(EquipSlot.WEAPON), b.inscribe(EquipSlot.WEAPON));
        assertEquals(a.pray(), b.pray());
        assertEquals(a.snapshot(), b.snapshot());
    }
}
