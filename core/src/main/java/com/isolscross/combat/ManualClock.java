// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

/** A clock that moves only when told to: by frame deltas while unpaused, or explicitly in tests. */
public final class ManualClock implements CombatClock {
    private double seconds;

    public void advance(double delta) {
        if (delta < 0) throw new IllegalArgumentException("Time cannot go back: " + delta);
        seconds += delta;
    }

    @Override
    public double seconds() {
        return seconds;
    }
}
