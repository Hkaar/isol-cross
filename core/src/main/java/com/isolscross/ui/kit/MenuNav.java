// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

/** Keyboard/hover selection over a list of rows, some of which may be disabled. */
public final class MenuNav {
    private int selected = -1;

    /** Selected row, or -1 for none. */
    public int selected() {
        return selected;
    }

    public void select(int index) {
        selected = index;
    }

    public void clear() {
        selected = -1;
    }

    /** Moves by {@code step} (+1/-1), wrapping and skipping disabled rows. False and unchanged if none is enabled. */
    public boolean move(int step, boolean[] enabled) {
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
    public void sync(boolean[] enabled) {
        if (selected >= enabled.length || (selected >= 0 && !enabled[selected])) selected = -1;
    }
}
