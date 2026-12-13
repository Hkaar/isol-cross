// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.isolscross.combat.EnemyTier;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Floor-run tunables from assets/data/run.json (spec §4.1, §4.3, §9). */
public record RunRules(
        MapRules map,
        int potionCarryLimit,
        ShopRules shop,
        double campfireRestFraction,
        Range standardGold,
        double standardPotionChance,
        Range eliteGold,
        int elitePotions,
        Range mimicGold,
        int mimicPotions,
        double chestSafeWeight,
        double chestTrapWeight,
        double chestMimicWeight,
        Range chestSafeGold,
        int chestSafePotions,
        double chestSafeItemChance,
        double dropRelicChance,
        double trapHpFraction,
        int trapBurnTiles,
        FloorScaling scaling,
        ScoreRules score,
        Map<DifficultyLevel, Difficulty> difficulties) {

    public RunRules {
        difficulties = Map.copyOf(difficulties);
    }

    public Difficulty difficulty(DifficultyLevel level) {
        return difficulties.get(level);
    }

    /** Inclusive integer range. */
    public record Range(int min, int max) {
        public boolean contains(int v) {
            return v >= min && v <= max;
        }

        public int roll(SeededRng rng) {
            return min + rng.nextInt(max - min + 1);
        }
    }

    /**
     * Per-path composition limits. Node counts exclude the boss except {@code pathNodes}, which
     * counts it. {@code eliteMinIndex} is the first path index an Elite may occupy.
     */
    public record MapRules(
            Range paths,
            Range pathNodes,
            Range combat,
            Range elite,
            Range shop,
            Range campfire,
            Range chest,
            int eliteMinIndex,
            int maxCrossLinks) {}

    /** Shop stock composition and prices; item and skill slots are filled only from unowned ones. */
    public record ShopRules(
            int potions,
            int potionPrice,
            int equipment,
            Range equipmentPrice,
            int relics,
            Range relicPrice,
            int skills,
            int skillPrice) {}

    public record ScoreRules(int perLetter, int standard, int elite, int boss) {
        public int defeatPoints(EnemyTier tier) {
            return switch (tier) {
                case STANDARD -> standard;
                case ELITE, MIMIC -> elite;
                case BOSS -> boss;
            };
        }
    }

    public static RunRules parse(String json) {
        var root = new JsonReader().parse(json);
        var map = require(root, "map");
        var shop = require(root, "shop");
        var weights = require(root, "chest_weights");
        var scaling = require(root, "scaling");
        var score = require(root, "score");
        var difficulty = require(root, "difficulty");
        return new RunRules(
                new MapRules(
                        range(map, "paths"),
                        range(map, "path_nodes"),
                        range(map, "combat"),
                        range(map, "elite"),
                        range(map, "shop"),
                        range(map, "campfire"),
                        range(map, "chest"),
                        require(map, "elite_min_index").asInt(),
                        require(map, "max_cross_links").asInt()),
                require(root, "potion_carry_limit").asInt(),
                new ShopRules(
                        require(shop, "potions").asInt(),
                        require(shop, "potion_price").asInt(),
                        require(shop, "equipment").asInt(),
                        range(shop, "equipment_price"),
                        require(shop, "relics").asInt(),
                        range(shop, "relic_price"),
                        require(shop, "skills").asInt(),
                        require(shop, "skill_price").asInt()),
                require(root, "campfire_rest_fraction").asDouble(),
                range(root, "standard_gold"),
                require(root, "standard_potion_chance").asDouble(),
                range(root, "elite_gold"),
                require(root, "elite_potions").asInt(),
                range(root, "mimic_gold"),
                require(root, "mimic_potions").asInt(),
                require(weights, "safe").asDouble(),
                require(weights, "trap").asDouble(),
                require(weights, "mimic").asDouble(),
                range(root, "chest_safe_gold"),
                require(root, "chest_safe_potions").asInt(),
                require(root, "chest_safe_item_chance").asDouble(),
                require(root, "drop_relic_chance").asDouble(),
                require(root, "trap_hp_fraction").asDouble(),
                require(root, "trap_burn_tiles").asInt(),
                new FloorScaling(
                        require(scaling, "enemy_hp_per_floor").asDouble(),
                        require(scaling, "enemy_damage_per_floor").asDouble(),
                        require(scaling, "gold_per_floor").asDouble(),
                        tierSets(require(scaling, "difficulty_tiers")),
                        require(scaling, "standard_burns_from_floor").asInt(),
                        require(scaling, "standard_burns").asInt(),
                        require(scaling, "elite_hazard_every_floors").asInt(),
                        require(scaling, "hazard_cap").asInt()),
                new ScoreRules(
                        require(score, "per_letter").asInt(),
                        require(score, "standard").asInt(),
                        require(score, "elite").asInt(),
                        require(score, "boss").asInt()),
                difficulties(difficulty));
    }

    private static Map<DifficultyLevel, Difficulty> difficulties(JsonValue root) {
        var out = new EnumMap<DifficultyLevel, Difficulty>(DifficultyLevel.class);
        for (var level : DifficultyLevel.values()) {
            var d = require(root, level.name());
            var fixed = new LinkedHashSet<Integer>();
            var tiers = d.get("fixed_tiers");
            for (var t = tiers == null ? null : tiers.child; t != null; t = t.next) fixed.add(t.asInt());
            out.put(level, new Difficulty(level, fixed, d.getInt("floor_shift", 0), require(d, "hints").asInt(),
                    require(d, "idle_seconds").asDouble(), require(d, "swift").asBoolean(),
                    require(d, "counter_delta").asInt(), d.getInt("counter_min", 1),
                    require(d, "score_multiplier").asDouble()));
        }
        return out;
    }

    private static List<Set<Integer>> tierSets(JsonValue array) {
        var out = new ArrayList<Set<Integer>>();
        for (var floor = array.child; floor != null; floor = floor.next) {
            var tiers = new LinkedHashSet<Integer>();
            for (var t = floor.child; t != null; t = t.next) tiers.add(t.asInt());
            out.add(tiers);
        }
        return out;
    }

    private static Range range(JsonValue parent, String name) {
        var v = require(parent, name);
        return new Range(require(v, "min").asInt(), require(v, "max").asInt());
    }

    private static JsonValue require(JsonValue parent, String name) {
        var v = parent.get(name);
        if (v == null) throw new IllegalArgumentException("Data JSON missing field: " + name);
        return v;
    }
}
