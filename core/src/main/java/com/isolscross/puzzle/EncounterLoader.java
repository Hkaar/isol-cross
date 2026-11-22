package com.isolscross.puzzle;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.List;

/** Parses §5.2 encounter JSON. Pure Java; needs no Gdx initialization. */
public final class EncounterLoader {
    private EncounterLoader() {}

    public static Encounter parse(String json) {
        var root = new JsonReader().parse(json);
        var size = require(root, "grid_size");
        var layoutJson = require(root, "layout");
        var clues = require(root, "clues");
        var layout = new String[layoutJson.size][];
        int r = 0;
        for (var row = layoutJson.child; row != null; row = row.next, r++) {
            layout[r] = row.asStringArray();
        }
        return new Encounter(
                require(root, "puzzle_id").asString(),
                size.getInt(0),
                size.getInt(1),
                require(root, "difficulty").asInt(),
                layout,
                entries(require(clues, "across")),
                entries(require(clues, "down")));
    }

    private static List<ClueEntry> entries(JsonValue arr) {
        var out = new ArrayList<ClueEntry>();
        for (var e = arr.child; e != null; e = e.next) {
            out.add(new ClueEntry(
                    require(e, "number").asInt(),
                    require(e, "row").asInt(),
                    require(e, "col").asInt(),
                    require(e, "answer").asString(),
                    require(e, "clue").asString()));
        }
        return List.copyOf(out);
    }

    private static JsonValue require(JsonValue parent, String name) {
        var v = parent.get(name);
        if (v == null) throw new IllegalArgumentException("Encounter JSON missing field: " + name);
        return v;
    }
}
