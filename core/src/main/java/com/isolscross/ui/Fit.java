package com.isolscross.ui;

/** Pure helpers for fitting text into a width. */
final class Fit {
    private Fit() {}

    /** Index of the first width that is {@code <= maxWidth}; the last index when none fits. */
    static int firstFitting(float[] widths, float maxWidth) {
        for (int i = 0; i < widths.length; i++) {
            if (widths[i] <= maxWidth) return i;
        }
        return widths.length - 1;
    }
}
