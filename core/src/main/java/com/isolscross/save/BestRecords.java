package com.isolscross.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

/** Local best depth and score (spec §4.4). */
public record BestRecords(int bestDepth, int bestScore) {
    public static final BestRecords NONE = new BestRecords(0, 0);

    /** {@code records} is the merged result; the flags say which values the finished run beat. */
    public record Update(BestRecords records, boolean newDepth, boolean newScore) {}

    public Update update(int depth, int score) {
        boolean newDepth = depth > bestDepth;
        boolean newScore = score > bestScore;
        return new Update(new BestRecords(Math.max(depth, bestDepth), Math.max(score, bestScore)), newDepth, newScore);
    }

    public String toJson() {
        var root = new JsonValue(JsonValue.ValueType.object);
        root.addChild("best_depth", new JsonValue(bestDepth));
        root.addChild("best_score", new JsonValue(bestScore));
        return root.toJson(JsonWriter.OutputType.json);
    }

    /** Null or blank input means no records yet. */
    public static BestRecords fromJson(String json) {
        if (json == null || json.isBlank()) return NONE;
        var root = new JsonReader().parse(json);
        return new BestRecords(root.getInt("best_depth", 0), root.getInt("best_score", 0));
    }

    public static BestRecords load(RecordStore store) {
        return fromJson(store.load());
    }

    public void save(RecordStore store) {
        store.save(toJson());
    }
}
