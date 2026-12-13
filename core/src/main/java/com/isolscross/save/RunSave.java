// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.isolscross.combat.PotionType;
import com.isolscross.error.SaveCorruptedException;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.ItemState;
import com.isolscross.items.SkillId;
import com.isolscross.map.FloorMap;
import com.isolscross.map.MapNode;
import com.isolscross.map.NodeType;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.run.RunRules;
import com.isolscross.run.RunSnapshot;
import com.isolscross.run.RunState;
import com.isolscross.run.Score;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;

/**
 * One autosave slot's JSON (spec §4.6). A run saved inside a node stores that node's entry
 * state, so resuming re-enters it with the same rng and reproduces its grid, stock, or chest roll.
 * The map is stored, not regenerated.
 */
public final class RunSave {
    static final int VERSION = 2;

    private RunSave() {}

    public static String toJson(RunState run) {
        return toJson(run.resumePoint());
    }

    public static String toJson(RunSnapshot s) {
        var root = object();
        root.addChild("version", new JsonValue(VERSION));
        // A string keeps all 64 bits regardless of how a reader treats large numbers.
        root.addChild("rng", new JsonValue(Long.toString(s.rngState())));
        root.addChild("difficulty", new JsonValue(s.difficulty().name()));
        root.addChild("floor", new JsonValue(s.floor()));
        root.addChild("map", map(s.map()));
        root.addChild("current", new JsonValue(s.currentNode()));
        root.addChild("visited", array(s.visited(), id -> new JsonValue((long) id)));
        root.addChild("in_node", new JsonValue(s.inNode()));
        root.addChild("max_hp", new JsonValue(s.maxHp()));
        root.addChild("hp", new JsonValue(s.hp()));
        root.addChild("gold", new JsonValue(s.gold()));
        root.addChild("potions", names(s.potions()));
        var equipment = new JsonValue(JsonValue.ValueType.array);
        for (var item : s.equipment()) {
            var o = object();
            o.addChild("id", new JsonValue(item.id().name()));
            o.addChild("strengthens", new JsonValue(item.strengthens()));
            o.addChild("inscriptions", names(item.inscriptions()));
            equipment.addChild(o);
        }
        root.addChild("equipment", equipment);
        var equipped = object();
        for (var slot : EquipSlot.values()) {
            var id = s.equipped().get(slot);
            if (id != null) equipped.addChild(slot.name(), new JsonValue(id.name()));
        }
        root.addChild("equipped", equipped);
        root.addChild("relics", names(s.relics()));
        root.addChild("skills", names(s.skills()));
        root.addChild("pending_burn_tiles", new JsonValue(s.pendingBurnTiles()));
        root.addChild("nodes_cleared", new JsonValue(s.nodesCleared()));
        var score = object();
        score.addChild("words", new JsonValue(s.score().words()));
        score.addChild("enemies", new JsonValue(s.score().enemies()));
        score.addChild("bosses", new JsonValue(s.score().bosses()));
        root.addChild("score", score);
        root.addChild("used_encounters", array(s.usedEncounters(), JsonValue::new));
        return root.toJson(JsonWriter.OutputType.json);
    }

    public static RunSnapshot snapshotFromJson(String json) {
        var root = new JsonReader().parse(json);
        int version = require(root, "version").asInt();
        if (version != VERSION) throw new IllegalArgumentException("Unsupported save version " + version);
        var equipment = new ArrayList<ItemState>();
        for (var o = require(root, "equipment").child; o != null; o = o.next) {
            equipment.add(new ItemState(ItemId.valueOf(require(o, "id").asString()), require(o, "strengthens").asInt(),
                    list(require(o, "inscriptions"), v -> Inscription.valueOf(v.asString()))));
        }
        var equipped = new EnumMap<EquipSlot, ItemId>(EquipSlot.class);
        for (var e = require(root, "equipped").child; e != null; e = e.next) {
            equipped.put(EquipSlot.valueOf(e.name()), ItemId.valueOf(e.asString()));
        }
        var score = require(root, "score");
        return new RunSnapshot(
                Long.parseLong(require(root, "rng").asString()),
                DifficultyLevel.valueOf(require(root, "difficulty").asString()),
                require(root, "floor").asInt(),
                map(require(root, "map")),
                require(root, "current").asInt(),
                list(require(root, "visited"), JsonValue::asInt),
                require(root, "in_node").asBoolean(),
                require(root, "max_hp").asInt(),
                require(root, "hp").asInt(),
                require(root, "gold").asInt(),
                list(require(root, "potions"), v -> PotionType.valueOf(v.asString())),
                equipment,
                equipped,
                list(require(root, "relics"), v -> ItemId.valueOf(v.asString())),
                list(require(root, "skills"), v -> SkillId.valueOf(v.asString())),
                require(root, "pending_burn_tiles").asInt(),
                require(root, "nodes_cleared").asInt(),
                new Score(require(score, "words").asInt(), require(score, "enemies").asInt(),
                        require(score, "bosses").asInt()),
                list(require(root, "used_encounters"), JsonValue::asString));
    }

    public static RunState fromJson(String json, RunRules rules) {
        return RunState.restore(snapshotFromJson(json), rules);
    }

    /** Writes the run's resume point to the slot. */
    public static void save(RunState run, SaveStore store) {
        store.save(toJson(run));
    }

    /** The saved run, or null when the slot is empty. */
    public static RunState load(SaveStore store, RunRules rules, int slot) throws SaveCorruptedException {
        var json = store.load();
        if (json == null || json.isBlank()) return null;
        try {
            return fromJson(json, rules);
        } catch (RuntimeException e) {
            throw new SaveCorruptedException(slot, "Save slot " + slot + " cannot be read", e);
        }
    }

    private static JsonValue map(FloorMap map) {
        var nodes = new JsonValue(JsonValue.ValueType.array);
        var edges = new JsonValue(JsonValue.ValueType.array);
        for (var n : map.nodes()) {
            var o = object();
            o.addChild("type", new JsonValue(n.type().name()));
            o.addChild("path", new JsonValue(n.path()));
            o.addChild("depth", new JsonValue(n.depth()));
            nodes.addChild(o);
            edges.addChild(array(map.next(n), m -> new JsonValue(m.id())));
        }
        var out = object();
        out.addChild("nodes", nodes);
        out.addChild("edges", edges);
        return out;
    }

    private static FloorMap map(JsonValue v) {
        var nodes = new ArrayList<MapNode>();
        for (var o = require(v, "nodes").child; o != null; o = o.next) {
            nodes.add(new MapNode(nodes.size(), NodeType.valueOf(require(o, "type").asString()),
                    require(o, "path").asInt(), require(o, "depth").asInt()));
        }
        var edges = new HashMap<Integer, List<Integer>>();
        int id = 0;
        for (var out = require(v, "edges").child; out != null; out = out.next) {
            edges.put(id++, list(out, JsonValue::asInt));
        }
        return new FloorMap(nodes, edges);
    }

    private static JsonValue object() {
        return new JsonValue(JsonValue.ValueType.object);
    }

    private static <T> JsonValue array(List<T> items, Function<T, JsonValue> toJson) {
        var out = new JsonValue(JsonValue.ValueType.array);
        for (var item : items) out.addChild(toJson.apply(item));
        return out;
    }

    private static JsonValue names(List<? extends Enum<?>> items) {
        var out = new JsonValue(JsonValue.ValueType.array);
        for (var item : items) out.addChild(new JsonValue(item.name()));
        return out;
    }

    private static <T> List<T> list(JsonValue array, Function<JsonValue, T> read) {
        var out = new ArrayList<T>();
        for (var v = array.child; v != null; v = v.next) out.add(read.apply(v));
        return out;
    }

    private static JsonValue require(JsonValue parent, String name) {
        var v = parent.get(name);
        if (v == null) throw new IllegalArgumentException("Save JSON missing field: " + name);
        return v;
    }
}
