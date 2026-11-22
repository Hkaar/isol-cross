package com.isolscross.run;

import com.isolscross.puzzle.Encounter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Encounter pool for one run; never hands out the same grid twice (spec §4.3). */
public final class EncounterLibrary {
    private final List<Encounter> all;
    private final Set<String> used;
    private String pinned;

    /** A library with its own used-id set, for runs that are never saved. */
    public EncounterLibrary(List<Encounter> encounters) {
        this(encounters, new HashSet<>());
    }

    /** Records picks in {@code run}, so a save carries them and a resumed run never repeats a grid. */
    public EncounterLibrary(List<Encounter> encounters, RunState run) {
        this(encounters, run.usedEncounterIds());
    }

    private EncounterLibrary(List<Encounter> encounters, Set<String> used) {
        this.all = List.copyOf(encounters);
        this.used = used;
    }

    public int size() {
        return all.size();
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
                for (var e : all) {
                    if (e.puzzleId().equals(id)) {
                        used.add(id);
                        return e;
                    }
                }
            }
        }
        var pool = new ArrayList<Encounter>();
        for (var e : all) {
            if (tier.matches(e) && difficulties.contains(e.difficulty()) && !used.contains(e.puzzleId())) pool.add(e);
        }
        if (pool.isEmpty()) {
            throw new IllegalStateException("No unused " + tier + " encounters left for tiers " + difficulties);
        }
        var pick = pool.get(rng.nextInt(pool.size()));
        used.add(pick.puzzleId());
        return pick;
    }
}
