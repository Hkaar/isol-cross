// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

/** Encounter tier by grid size (spec §3.1): standard 5×5/6×6, elite 7×7/8×8, boss phases 6×6/7×7. */
public enum GridTier {
    STANDARD,
    ELITE,
    BOSS;

    /** Smallest allowed {@code max(rows, cols)}. */
    public int minSize() {
        return switch (this) {
            case STANDARD -> 0;
            case ELITE -> 7;
            case BOSS -> 6;
        };
    }

    /** Largest allowed {@code max(rows, cols)}. */
    public int maxSize() {
        return switch (this) {
            case STANDARD -> 6;
            case ELITE -> Integer.MAX_VALUE;
            case BOSS -> 7;
        };
    }
}
