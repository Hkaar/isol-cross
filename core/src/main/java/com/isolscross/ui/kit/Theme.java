// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

/** Layout and spacing tokens shared by every screen; the single place to tune the look. */
public final class Theme {
    private Theme() {}

    public static final float W = 1280, H = 720;
    public static final float SPACE_XS = 4, SPACE_S = 8, SPACE_M = 12, SPACE_L = 16, SPACE_XL = 24, SPACE_XXL = 32;
    /** Screen edge to content; also the y of the bottom button row. */
    public static final float MARGIN = 24;
    /** Between sibling panels, cards and columns. */
    public static final float GUTTER = 16;
    /** Frame to content inside every Panel and Card. */
    public static final float PANEL_PAD = 16;
    /** Card padding for small buttons (combat skill bar). */
    public static final float COMPACT_PAD = 12;
    /** Panel title row to the panel's content. */
    public static final float PANEL_TITLE_GAP = 12;
    public static final float ICON_GAP = 12;
    /** Between stacked text blocks inside a card. */
    public static final float BLOCK_GAP = 8;
    public static final float ROW_H = 34;
    public static final float PICKER_ROW_H = 40;
    public static final float MENU_ROW_H = 48;
    /** Label inset of a left-aligned option row; the cursor centre sits at x + CURSOR_INSET. */
    public static final float LIST_TEXT_INSET = 28, CURSOR_INSET = 12;
    public static final float BUTTON_H = 44, BUTTON_MIN_W = 180, BUTTON_MAX_W = 340, BUTTON_PAD_X = 28;
    public static final float TOP_BAR_Y = 680, TOP_BAR_H = 40;
    public static final float BANNER_CY = 640, BANNER_H = 44, BANNER_PAD_X = 48;
    /** Top edge of the first content row under a banner. */
    public static final float CONTENT_TOP = 594;
    /** Lowest content y on screens with a bottom-right primary button. */
    public static final float CONTENT_BOTTOM = MARGIN + BUTTON_H + GUTTER;
    public static final float TIP_MIN_W = 220, TIP_MAX_W = 460, TIP_OFFSET = 18, TIP_EDGE = 8, TIP_TOP_LIMIT = 712;
    public static final float DIALOGUE_W = 960, DIALOGUE_MIN_H = 104, DIALOGUE_PAD_X = 28, DIALOGUE_PAD_Y = 20;
    public static final float GHOST_ALPHA = 0.25f;
}
