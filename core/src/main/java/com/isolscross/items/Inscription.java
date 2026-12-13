// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

/** Re-forge "Inscribe" pool (spec §4.2; pool defined in spec §9). Amounts live in items.json. */
public enum Inscription {
    /** ATTACK words gain flat damage. */
    KEEN_EDGE,
    /** RECOVER words also grant Shield. */
    WARDING,
    /** MANA words grant extra mana. */
    DEVOTION,
    /** Intersection Combo gains extra percent per crossing letter. */
    BINDING,
    /** Completing a word of 6+ letters heals HP. */
    LITANY
}
