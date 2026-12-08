package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.JsonReader;
import com.isolscross.puzzle.ActionType;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * UI colors. Action-type colors come from a palette set in assets/data/palettes.json (default or a
 * colorblind set) applied at startup and from Settings. Color is never the only signal: every action
 * type also has an icon and a cell pattern (see {@link SlotArt}).
 */
public final class Palette {
    private Palette() {}

    public static final Color BACKGROUND = new Color(0.09f, 0.08f, 0.11f, 1f);
    public static final Color PANEL = new Color(0.16f, 0.14f, 0.19f, 1f);
    public static final Color TEXT = new Color(0.92f, 0.9f, 0.85f, 1f);
    public static final Color TEXT_DIM = new Color(0.55f, 0.53f, 0.5f, 1f);
    public static final Color CELL = new Color(0.97f, 0.95f, 0.9f, 1f);
    public static final Color CELL_BORDER = new Color(0.2f, 0.18f, 0.22f, 1f);
    public static final Color LETTER_TYPED = new Color(0.12f, 0.2f, 0.5f, 1f);
    public static final Color LETTER_LOCKED = new Color(0.08f, 0.07f, 0.08f, 1f);
    public static final Color ACTIVE = new Color(0.95f, 0.75f, 0.2f, 1f);
    public static final Color WRONG = new Color(0.9f, 0.15f, 0.15f, 1f);
    public static final Color HP = new Color(0.75f, 0.2f, 0.25f, 1f);
    public static final Color FAITH = new Color(0.3f, 0.5f, 0.95f, 1f);
    public static final Color SHIELD = new Color(0.7f, 0.72f, 0.78f, 1f);
    public static final Color BAR_BACK = new Color(0.25f, 0.23f, 0.27f, 1f);
    public static final Color OVERLAY = new Color(0f, 0f, 0f, 0.7f);
    public static final Color LETTER_REVEALED = new Color(0.45f, 0.2f, 0.55f, 1f);
    public static final Color BURN = new Color(0.95f, 0.45f, 0.1f, 1f);
    public static final Color CRITICAL = new Color(1f, 0.85f, 0.3f, 1f);
    public static final Color LOCK_SHADE = new Color(0.1f, 0.09f, 0.12f, 0.7f);
    public static final Color TOPBAR = new Color(0.07f, 0.065f, 0.10f, 1f);
    public static final Color DIALOGUE_FILL = new Color(0.05f, 0.045f, 0.07f, 0.96f);
    public static final Color SLOT_OUTLINE = new Color(0.62f, 0.50f, 0.28f, 0.32f);
    public static final Color FRAME = new Color(0.62f, 0.50f, 0.28f, 1f);
    public static final Color EDGE_LIGHT = new Color(0.30f, 0.27f, 0.36f, 1f);
    public static final Color EDGE_DARK = new Color(0.07f, 0.06f, 0.09f, 1f);
    public static final Color PARCHMENT = new Color(0.80f, 0.70f, 0.52f, 1f);
    public static final Color PARCHMENT_SHADE = new Color(0.58f, 0.47f, 0.30f, 1f);
    public static final Color PARCHMENT_INK = new Color(0.16f, 0.11f, 0.08f, 1f);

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
