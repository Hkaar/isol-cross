// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.JsonReader;
import com.isolscross.puzzle.ActionType;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * UI colors, drawn from the VFX pack's cream/peach/rose tones over plum darks (the art uses the same
 * palette, see tools HolyPalette). Action-type colors come from a palette set in assets/data/palettes.json (default or a
 * colorblind set) applied at startup and from Settings. Color is never the only signal: every action
 * type also has an icon and a cell pattern (see {@link SlotArt}).
 */
public final class Palette {
    private Palette() {}

    public static final Color BACKGROUND = Color.valueOf("1a1018ff");
    public static final Color PANEL = Color.valueOf("33202eff");
    public static final Color TEXT = Color.valueOf("fef8d9ff");
    public static final Color TEXT_DIM = Color.valueOf("d8c8bcff");
    public static final Color CELL = Color.valueOf("fef8d9ff");
    public static final Color CELL_BORDER = Color.valueOf("33202eff");
    public static final Color LETTER_TYPED = new Color(0.12f, 0.2f, 0.5f, 1f);
    public static final Color LETTER_LOCKED = Color.valueOf("1a1018ff");
    public static final Color ACTIVE = Color.valueOf("fcf1b4ff");
    public static final Color WRONG = new Color(0.9f, 0.15f, 0.15f, 1f);
    public static final Color HP = new Color(0.75f, 0.2f, 0.25f, 1f);
    public static final Color FAITH = new Color(0.3f, 0.5f, 0.95f, 1f);
    public static final Color SHIELD = new Color(0.7f, 0.72f, 0.78f, 1f);
    public static final Color BAR_BACK = Color.valueOf("523040ff");
    public static final Color TIP_BACKDROP = new Color(0f, 0f, 0f, 0.5f);
    public static final Color OVERLAY = new Color(0f, 0f, 0f, 0.7f);
    public static final Color LETTER_REVEALED = Color.valueOf("7a4652ff");
    public static final Color BURN = new Color(0.95f, 0.45f, 0.1f, 1f);
    public static final Color CRITICAL = Color.valueOf("fcf1b4ff");
    public static final Color LOCK_SHADE = Color.valueOf("1a1018b2");
    public static final Color TOPBAR = Color.valueOf("1a1018ff");
    public static final Color DIALOGUE_FILL = Color.valueOf("1a1018f5");
    public static final Color FRAME = Color.valueOf("d09180ff");
    public static final Color EDGE_LIGHT = Color.valueOf("523040ff");
    public static final Color EDGE_DARK = Color.valueOf("120a10ff");
    public static final Color PARCHMENT = Color.valueOf("efd1b8ff");
    public static final Color PARCHMENT_SHADE = Color.valueOf("d09180ff");
    public static final Color PARCHMENT_INK = Color.valueOf("33202eff");

    private static final Map<ActionType, Color> BASE = new EnumMap<>(ActionType.class);
    private static final Map<ActionType, Color> TINT = new EnumMap<>(ActionType.class);
    private static final Map<ActionType, Color> INK = new EnumMap<>(ActionType.class);

    static {
        for (var t : ActionType.values()) {
            BASE.put(t, new Color(Color.WHITE));
            TINT.put(t, new Color(Color.WHITE));
            INK.put(t, new Color(Color.WHITE));
        }
    }

    /** Switches the action-type colors in place, so every holder of these Color objects sees the change. */
    public static void apply(Map<ActionType, Color> colors) {
        for (var t : ActionType.values()) {
            var base = BASE.get(t).set(colors.get(t));
            TINT.get(t).set(base).lerp(Color.WHITE, 0.78f);
            INK.get(t).set(base).lerp(TINT.get(t), 0.45f);
        }
    }

    /** Parses assets/data/palettes.json: name → action-type colors, in file order. */
    public static Map<String, Map<ActionType, Color>> parseSets(String json) {
        var out = new LinkedHashMap<String, Map<ActionType, Color>>();
        for (var set = new JsonReader().parse(json).child; set != null; set = set.next) {
            var colors = new EnumMap<ActionType, Color>(ActionType.class);
            for (var t : ActionType.values()) {
                var hex = set.getString(t.name().toLowerCase(), null);
                if (hex == null) throw new IllegalArgumentException("Palette " + set.name + " missing " + t);
                colors.put(t, Color.valueOf(hex));
            }
            out.put(set.name, colors);
        }
        return out;
    }

    public static Color of(ActionType t) {
        return BASE.get(t);
    }

    /** Light background tint for cells, so letters stay readable over the pattern. */
    public static Color tintOf(ActionType t) {
        return TINT.get(t);
    }

    public static Color inkOf(ActionType t) {
        return INK.get(t);
    }
}
