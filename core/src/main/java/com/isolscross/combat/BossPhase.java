// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

/** One Floor Boss phase (spec §4.5): its own HP pool, attack pattern, and a fresh grid. */
public record BossPhase(int hp, int damage, int interval, boolean burnOnAttack) {}
