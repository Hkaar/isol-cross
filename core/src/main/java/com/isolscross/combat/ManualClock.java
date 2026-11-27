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
