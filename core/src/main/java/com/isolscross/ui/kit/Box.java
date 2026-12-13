// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

/** An immutable rectangle with slicing helpers for top-down layout (y grows upward). */
public record Box(float x, float y, float w, float h) {
    public static Box fromTop(float x, float top, float w, float h) {
        return new Box(x, top - h, w, h);
    }

    public float top() { return y + h; }
    public float right() { return x + w; }
    public float cx() { return x + w / 2; }
    public float cy() { return y + h / 2; }

    public boolean contains(float px, float py) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    public Box inset(float all) { return inset(all, all); }

    public Box inset(float dx, float dy) { return new Box(x + dx, y + dy, w - 2 * dx, h - 2 * dy); }

    public Box takeTop(float amount) { return new Box(x, top() - amount, w, amount); }
    public Box dropTop(float amount) { return new Box(x, y, w, h - amount); }
    public Box takeBottom(float amount) { return new Box(x, y, w, amount); }
    public Box dropBottom(float amount) { return new Box(x, y + amount, w, h - amount); }
    public Box takeLeft(float amount) { return new Box(x, y, amount, h); }
    public Box dropLeft(float amount) { return new Box(x + amount, y, w - amount, h); }
    public Box takeRight(float amount) { return new Box(right() - amount, y, amount, h); }
    public Box dropRight(float amount) { return new Box(x, y, w - amount, h); }

    /** A w by h box centred in this one, on whole pixels. */
    public Box centered(float bw, float bh) {
        return new Box(Math.round(x + (w - bw) / 2f), Math.round(y + (h - bh) / 2f), bw, bh);
    }

    public com.badlogic.gdx.math.Rectangle into(com.badlogic.gdx.math.Rectangle out) {
        return out.set(x, y, w, h);
    }

    /** Equal-width columns; the last takes the rounding remainder. */
    public Box[] columns(int n, float gap) {
        var out = new Box[n];
        float cw = (float) Math.floor((w - gap * (n - 1)) / n);
        for (int i = 0; i < n; i++) {
            float cx = x + i * (cw + gap);
            out[i] = new Box(cx, y, i == n - 1 ? right() - cx : cw, h);
        }
        return out;
    }
}
