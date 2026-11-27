package com.isolscross.ui;

/** Keyboard/hover selection over a list of rows, some of which may be disabled. */
final class MenuNav {
    private int selected = -1;

    /** Selected row, or -1 for none. */
    int selected() {
        return selected;
    }

    void select(int index) {
        selected = index;
    }

    void clear() {
        selected = -1;
    }

    /** Moves by {@code step} (+1/-1), wrapping and skipping disabled rows. False and unchanged if none is enabled. */
    boolean move(int step, boolean[] enabled) {
        int n = enabled.length;
        int from = selected >= 0 && selected < n ? selected : (step > 0 ? -1 : n);
        for (int k = 1; k <= n; k++) {
            int i = Math.floorMod(from + step * k, n);
            if (enabled[i]) {
                selected = i;
                return true;
            }
        }
        return false;
    }

    /** Drops a selection that is out of range or on a disabled row. */
    void sync(boolean[] enabled) {
        if (selected >= enabled.length || (selected >= 0 && !enabled[selected])) selected = -1;
    }
}
