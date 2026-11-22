package com.isolscross.run;

import com.isolscross.puzzle.Encounter;

/** Encounter tier by grid size (spec §3.1): standard 5×5/6×6, elite 7×7/8×8, boss phases 6×6/7×7. */
public enum GridTier {
    STANDARD,
    ELITE,
    BOSS;

    public boolean matches(Encounter e) {
        int size = Math.max(e.rows(), e.cols());
        return switch (this) {
            case STANDARD -> size <= 6;
            case ELITE -> size >= 7;
            case BOSS -> size == 6 || size == 7;
        };
    }
}
