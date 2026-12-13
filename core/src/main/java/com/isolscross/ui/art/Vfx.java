// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

/** Combat effect sheets in {@code assets/art/}: one row of {@code frames} frames, each {@code frameW}×{@code frameH}. */
public enum Vfx {
    HEAL("vfx_heal", 12, 64, 64),
    HEAVENS_FURY("vfx_heavens_fury", 12, 128, 128),
    HOLY_NOVA("vfx_holy_nova", 10, 128, 64),
    HOLY_SHIELD("vfx_holy_shield", 11, 64, 64),
    HOLY_SLASH_A("vfx_holy_slash_a", 5, 64, 64),
    HOLY_SLASH_B("vfx_holy_slash_b", 4, 64, 64),
    HOLY_SLASH_C("vfx_holy_slash_c", 7, 64, 64),
    SMITE("vfx_smite", 11, 64, 64),
    SWORD_OF_JUSTICE("vfx_sword_of_justice", 13, 64, 128);

    public static final float FPS = 10f;

    private final String sheet;
    private final int frames;
    private final int frameW;
    private final int frameH;

    Vfx(String sheet, int frames, int frameW, int frameH) {
        this.sheet = sheet;
        this.frames = frames;
        this.frameW = frameW;
        this.frameH = frameH;
    }

    public String sheet() { return sheet; }
    public int frames() { return frames; }
    public int frameW() { return frameW; }
    public int frameH() { return frameH; }

    public float duration() {
        return frames / FPS;
    }

    /** Frame shown {@code age} seconds after the effect started. */
    public int frame(float age) {
        return Math.min(frames - 1, (int) (age * FPS));
    }

    /** Longer words get the bigger slash; no randomness, so a resumed combat shows the same effects. */
    public static Vfx slashFor(int wordLength) {
        if (wordLength <= 3) return HOLY_SLASH_A;
        return wordLength == 4 ? HOLY_SLASH_B : HOLY_SLASH_C;
    }
}
