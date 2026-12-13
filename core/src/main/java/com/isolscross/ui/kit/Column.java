// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

/** A top-down layout cursor: each {@link #next} hands out a full-width row and moves down. */
public final class Column {
    private final float x, w;
    private float top;

    public Column(float x, float top, float w) {
        this.x = x;
        this.top = top;
        this.w = w;
    }

    public Box next(float h) {
        var row = Box.fromTop(x, top, w, h);
        top -= h;
        return row;
    }

    public void gap(float g) { top -= g; }

    /** Current top edge: where the next row starts. */
    public float y() { return top; }
}
