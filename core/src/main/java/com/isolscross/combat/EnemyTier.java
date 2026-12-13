// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.isolscross.run.GridTier;

public enum EnemyTier {
    STANDARD,
    ELITE,
    MIMIC,
    BOSS;

    public GridTier gridTier() {
        return switch (this) {
            case STANDARD -> GridTier.STANDARD;
            case ELITE, MIMIC -> GridTier.ELITE;
            case BOSS -> GridTier.BOSS;
        };
    }
}
