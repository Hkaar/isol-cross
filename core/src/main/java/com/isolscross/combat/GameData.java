// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.isolscross.puzzle.PuzzleEngine.ActionShares;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Parses balance.json and enemies.json. Pure Java; needs no Gdx initialization. */
public final class GameData {
    private GameData() {}

    public static Balance parseBalance(String json) {
        var root = new JsonReader().parse(json);
        var player = require(root, "player");
        var combat = require(root, "combat");
        var shares = require(combat, "action_shares");
        var potions = require(root, "potions");
        return new Balance(
                require(player, "max_hp").asInt(),
                require(player, "base_attack").asDouble(),
                require(player, "base_defense").asDouble(),
                require(player, "mana_per_letter").asDouble(),
                require(player, "starting_mana").asInt(),
                require(player, "mana_cap").asInt(),
                require(player, "mana_per_enemy_hit").asInt(),
                require(combat, "shield_decay").asDouble(),
                require(combat, "auto_complete_multiplier").asDouble(),
                require(combat, "critical_multiplier").asDouble(),
                require(combat, "intersection_bonus").asDouble(),
                new ActionShares(require(shares, "recover").asDouble(), require(shares, "mana").asDouble()),
                require(combat, "burn_damage").asInt(),
                require(combat, "locked_cell_moves").asInt(),
                require(potions, "healing_hp").asInt(),
                require(potions, "mana").asInt(),
                require(potions, "reveal_cells").asInt(),
                require(combat, "swift_multiplier").asDouble(),
                require(combat, "swift_window_seconds").asDouble());
    }

    /** A Floor Boss lists {@code phases} instead of top-level hp/damage/interval, which then mirror phase 1. */
    public static Map<String, EnemyDef> parseEnemies(String json) {
        var root = new JsonReader().parse(json);
        var out = new HashMap<String, EnemyDef>();
        for (var e = root.child; e != null; e = e.next) {
            var rules = new ArrayList<BrainFreezeRule>();
            for (var r = child(e, "brain_freeze"); r != null; r = r.next) {
                rules.add(new BrainFreezeRule(
                        BrainFreezeRule.Effect.valueOf(require(r, "effect").asString()),
                        require(r, "chance").asDouble(),
                        require(r, "amount").asInt(),
                        r.getInt("limit", 0)));
            }
            var traits = new EnemyTraits(List.copyOf(rules), e.getInt("start_burns", 0),
                    e.getInt("start_locks", 0), e.getInt("lock_every_attacks", 0));
            var traitsFrom = new ArrayList<String>();
            for (var t = child(e, "traits_from"); t != null; t = t.next) traitsFrom.add(t.asString());
            var phases = new ArrayList<BossPhase>();
            for (var p = child(e, "phases"); p != null; p = p.next) {
                phases.add(new BossPhase(require(p, "hp").asInt(), require(p, "damage").asInt(),
                        require(p, "interval").asInt(), p.getBoolean("burn_on_attack", false)));
            }
            var tier = EnemyTier.valueOf(require(e, "tier").asString());
            if (phases.isEmpty()) {
                int hp = require(e, "hp").asInt();
                out.put(e.name, new EnemyDef(e.name, tier, hp, e.getInt("hp_max", hp), require(e, "damage").asInt(),
                        require(e, "interval").asInt(), traits, List.copyOf(traitsFrom), List.of()));
            } else {
                var first = phases.get(0);
                out.put(e.name, new EnemyDef(e.name, tier, first.hp(), first.hp(), first.damage(), first.interval(),
                        traits, List.copyOf(traitsFrom), List.copyOf(phases)));
            }
        }
        return Map.copyOf(out);
    }

    private static JsonValue child(JsonValue parent, String name) {
        var v = parent.get(name);
        return v == null ? null : v.child;
    }

    private static JsonValue require(JsonValue parent, String name) {
        var v = parent.get(name);
        if (v == null) throw new IllegalArgumentException("Data JSON missing field: " + name);
        return v;
    }
}
