// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

/**
 * Combat time in seconds, for Swift and idle assist (spec §3.8). Injected so timing is testable and so it
 * stops while the game is paused or a menu or tooltip is open; never read wall-clock time directly.
 */
@FunctionalInterface
public interface CombatClock {
    double seconds();
}
