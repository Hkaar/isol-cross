// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

import com.isolscross.run.RunSnapshot;

/** The run save slots, numbered 1..{@link #COUNT}, each holding one autosave (spec §4.6). */
public final class SaveSlots {
    public static final int COUNT = 3;

    private static final String LEGACY_KEY = "run";
    private static final String KEY_PREFIX = "run.";

    /** What a slot holds; {@code run} is set only for {@link Status#RUN}. */
    public record Info(Status status, RunSnapshot run) {
        public enum Status { EMPTY, RUN, UNREADABLE }
    }

    private final KeyValueStore kv;

    public SaveSlots(KeyValueStore kv) {
        this.kv = kv;
    }

    /** The store for one slot. */
    public SaveStore store(int slot) {
        if (slot < 1 || slot > COUNT) throw new IllegalArgumentException("No save slot " + slot);
        var key = KEY_PREFIX + slot;
        return new SaveStore() {
            @Override public String load() { return kv.get(key); }
            @Override public void save(String json) { kv.put(key, json); }
            @Override public void delete() { kv.remove(key); }
        };
    }

    /** Never throws: a save this version can't read comes back as {@link Info.Status#UNREADABLE}. */
    public Info info(int slot) {
        var json = store(slot).load();
        if (json == null || json.isBlank()) return new Info(Info.Status.EMPTY, null);
        try {
            return new Info(Info.Status.RUN, RunSave.snapshotFromJson(json));
        } catch (RuntimeException unreadable) {
            return new Info(Info.Status.UNREADABLE, null);
        }
    }

    /**
     * Before slots, one run lived under a single key. It moves into slot 1 unless that slot already holds
     * a run; the old key is removed either way, so this does nothing the second time.
     */
    public void migrateLegacy() {
        var old = kv.get(LEGACY_KEY);
        if (old == null) return;
        var first = store(1);
        if (first.load() == null) first.save(old);
        kv.remove(LEGACY_KEY);
    }
}
