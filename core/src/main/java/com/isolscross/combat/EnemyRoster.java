// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class EnemyRoster {
    private final Map<String, EnemyDef> defs;

    public EnemyRoster(Map<String, EnemyDef> defs) {
        this.defs = Map.copyOf(defs);
        for (var d : defs.values()) {
            for (var source : d.traitsFrom()) {
                if (!defs.containsKey(source)) {
                    throw new IllegalArgumentException(d.id() + " borrows traits from unknown enemy " + source);
                }
            }
        }
    }

    /** Spawns a random enemy of {@code tier}; ids are sorted first so the same seed picks the same enemy. */
    public Foe spawn(EnemyTier tier, SeededRng rng) {
        var pool = new ArrayList<EnemyDef>();
        for (var d : defs.values()) if (d.tier() == tier) pool.add(d);
        if (pool.isEmpty()) throw new IllegalStateException("No enemies of tier " + tier);
        pool.sort(Comparator.comparing(EnemyDef::id));
        return spawn(pool.get(rng.nextInt(pool.size())), rng);
    }

    public Foe spawn(String id, SeededRng rng) {
        var d = defs.get(id);
        if (d == null) throw new IllegalArgumentException("Unknown enemy " + id);
        return spawn(d, rng);
    }

    private Foe spawn(EnemyDef d, SeededRng rng) {
        int hp = d.hpMin() + (d.hpMax() > d.hpMin() ? rng.nextInt(d.hpMax() - d.hpMin() + 1) : 0);
        var source = d;
        if (!d.traitsFrom().isEmpty()) {
            List<String> ids = d.traitsFrom();
            source = defs.get(ids.get(rng.nextInt(ids.size())));
        }
        return new Foe(d.id(), d.tier(), hp, d.damage(), d.interval(), source.traits(), source.id(), d.phases());
    }
}
