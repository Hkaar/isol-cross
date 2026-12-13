// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.puzzle.ContentStore;
import com.isolscross.puzzle.Encounter;
import com.isolscross.puzzle.EncounterValidator;
import java.util.HashSet;
import java.util.Set;

/** Encounter pool for one run, drawn from content.db; never hands out the same grid twice (spec §4.3). */
public final class EncounterLibrary {
    private final ContentStore store;
    private final Set<String> used;
    private String pinned;

    /** A library with its own used-id set, for runs that are never saved. */
    public EncounterLibrary(ContentStore store) {
        this(store, new HashSet<>());
    }

    /** Records picks in {@code run}, so a save carries them and a resumed run never repeats a grid. */
    public EncounterLibrary(ContentStore store, RunState run) {
        this(store, run.usedEncounterIds());
    }

    private EncounterLibrary(ContentStore store, Set<String> used) {
        this.store = store;
        this.used = used;
    }

    /**
     * The next {@link #next} call returns this encounter, ignoring tier and difficulty and without
     * drawing from the rng, provided it exists and is unused; otherwise that call draws normally.
     */
    public void pinNext(String puzzleId) {
        pinned = puzzleId;
    }

    public Encounter next(SeededRng rng, Set<Integer> difficulties, GridTier tier) {
        if (pinned != null) {
            var id = pinned;
            pinned = null;
            if (!used.contains(id)) {
                var found = store.encounter(id);
                if (found.isPresent()) {
                    used.add(id);
                    return validated(found.get());
                }
            }
        }
        // The store returns ids sorted, so the same seed draws the same grid on a resumed combat.
        var pool = store.puzzleIds(difficulties, tier.minSize(), tier.maxSize());
        pool = pool.stream().filter(id -> !used.contains(id)).toList();
        if (pool.isEmpty()) {
            throw new IllegalStateException("No unused " + tier + " encounters left for tiers " + difficulties);
        }
        var id = pool.get(rng.nextInt(pool.size()));
        var pick = validated(store.encounter(id).orElseThrow(() -> new IllegalStateException("Missing encounter " + id)));
        used.add(id);
        return pick;
    }

    private static Encounter validated(Encounter e) {
        var issues = EncounterValidator.validate(e);
        if (!issues.isEmpty()) throw new IllegalStateException("Invalid encounter " + e.puzzleId() + ": " + issues);
        return e;
    }
}
