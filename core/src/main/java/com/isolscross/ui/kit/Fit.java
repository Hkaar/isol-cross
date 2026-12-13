// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

/** Pure helpers for fitting text into a width. */
public final class Fit {
    private Fit() {}

    /** Index of the first width that is {@code <= maxWidth}; the last index when none fits. */
    public static int firstFitting(float[] widths, float maxWidth) {
        for (int i = 0; i < widths.length; i++) {
            if (widths[i] <= maxWidth) return i;
        }
        return widths.length - 1;
    }
}
