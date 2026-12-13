// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.EnumMap;
import java.util.Map;

/**
 * Item, inscription, skill, and Critical Tile numbers from assets/data/items.json (spec §4.2, §9).
 * {@code primaries} holds each equipment's un-strengthened primary bonus.
 */
public record ItemRules(
        Map<ItemId, Integer> primaries,
        int bladeMinLength,
        int mantleMinLength,
        double mantleShieldDecay,
        double rosaryIntersectionBonus,
        double strengthenMultiplier,
        int vowelStoneShield,
        int vowelStoneMinVowels,
        int censerHeal,
        Map<Inscription, Double> inscriptions,
        int litanyMinLength,
        Map<SkillId, Integer> skillCosts,
        int crossSlashSplash,
        int criticalTilesPerGrid) {

    public ItemRules {
        primaries = Map.copyOf(primaries);
        inscriptions = Map.copyOf(inscriptions);
        skillCosts = Map.copyOf(skillCosts);
    }

    public static ItemRules parse(String json) {
        var root = new JsonReader().parse(json);
        var equipment = require(root, "equipment");
        var blade = require(equipment, ItemId.THESAURUS_BLADE.name());
        var mantle = require(equipment, ItemId.PENITENTS_MANTLE.name());
        var rosary = require(equipment, ItemId.ROSARY_OF_CROSSINGS.name());
        var primaries = new EnumMap<ItemId, Integer>(ItemId.class);
        primaries.put(ItemId.THESAURUS_BLADE, require(blade, "primary").asInt());
        primaries.put(ItemId.PENITENTS_MANTLE, require(mantle, "primary").asInt());
        primaries.put(ItemId.ROSARY_OF_CROSSINGS, require(rosary, "primary").asInt());
        var relics = require(root, "relics");
        var vowelStone = require(relics, ItemId.VOWEL_STONE.name());
        require(relics, ItemId.SAINTS_KNUCKLEBONE.name());
        var censer = require(relics, ItemId.CRACKED_CENSER.name());
        var inscriptionNode = require(root, "inscriptions");
        var inscriptions = new EnumMap<Inscription, Double>(Inscription.class);
        for (var i : Inscription.values()) inscriptions.put(i, require(inscriptionNode, i.name()).asDouble());
        var skills = require(root, "skills");
        var costs = new EnumMap<SkillId, Integer>(SkillId.class);
        for (var s : SkillId.values()) costs.put(s, require(require(skills, s.name()), "cost").asInt());
        return new ItemRules(
                primaries,
                require(blade, "min_length").asInt(),
                require(mantle, "min_length").asInt(),
                require(mantle, "shield_decay").asDouble(),
                require(rosary, "intersection_bonus").asDouble(),
                require(root, "strengthen_multiplier").asDouble(),
                require(vowelStone, "shield").asInt(),
                require(vowelStone, "min_vowels").asInt(),
                require(censer, "heal").asInt(),
                inscriptions,
                require(root, "litany_min_length").asInt(),
                costs,
                require(require(skills, SkillId.CROSS_SLASH.name()), "splash_damage").asInt(),
                require(root, "critical_tiles_per_grid").asInt());
    }

    /** Applies {@code strengthens} Strengthen re-forges: ×multiplier each, rounded up (5 → 8 → 12). */
    public int strengthened(int primary, int strengthens) {
        int value = primary;
        for (int i = 0; i < strengthens; i++) value = (int) Math.ceil(value * strengthenMultiplier - 1e-9);
        return value;
    }

    /** The item's primary bonus after its Strengthens; 0 for relics. */
    public int primary(ItemState item) {
        Integer base = primaries.get(item.id());
        return base == null ? 0 : strengthened(base, item.strengthens());
    }

    public int skillCost(SkillId skill) {
        return skillCosts.get(skill);
    }

    /** Whole-number amount of an Inscription (all but Binding, which is a rate). */
    public int inscriptionAmount(Inscription inscription) {
        return (int) Math.round(inscriptions.get(inscription));
    }

    private static JsonValue require(JsonValue parent, String name) {
        var v = parent.get(name);
        if (v == null) throw new IllegalArgumentException("Data JSON missing field: " + name);
        return v;
    }
}
