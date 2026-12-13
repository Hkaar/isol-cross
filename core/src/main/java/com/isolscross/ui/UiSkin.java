// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonReader;
import com.isolscross.ui.art.Sprites;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Optional UI art slots. Each slot is an image in assets/art (PNG or .sprite); a slot with no file keeps
 * the built-in flat look, so art can be added one piece at a time.
 * <ul>
 *   <li>{@code bg_<screen>}: full-screen background, stretched to 1280×720.</li>
 *   <li>Nine-patch frames, insets in assets/data/ui.json (an int, or [left, right, top, bottom]): {@code ui_panel} (menus, tooltips, prompts),
 *   {@code ui_button}, {@code ui_button_disabled}, {@code ui_button_active} (highlighted clue or hovered/selected
 *   button), {@code ui_bar_frame} (drawn over the enemy HP bar), {@code ui_grid_frame} (around the crossword),
 *   {@code ui_banner} (title ribbon), {@code ui_slot} (potion/gear/relic slot in the top bar).</li>
 * </ul>
 */
public final class UiSkin {
    public static final String PANEL = "ui_panel";
    public static final String BUTTON = "ui_button";
    public static final String BUTTON_DISABLED = "ui_button_disabled";
    public static final String BUTTON_ACTIVE = "ui_button_active";
    public static final String BAR_FRAME = "ui_bar_frame";
    public static final String GRID_FRAME = "ui_grid_frame";
    public static final String BANNER = "ui_banner";
    public static final String SLOT = "ui_slot";

    private final Sprites sprites;
    private final Map<String, int[]> insets;
    private final Map<String, Optional<NinePatch>> patches = new HashMap<>();

    public UiSkin(Sprites sprites, String uiJson) {
        this.sprites = sprites;
        this.insets = new HashMap<>();
        var root = new JsonReader().parse(uiJson).get("nine_patch_insets");
        if (root == null) throw new IllegalArgumentException("Data JSON missing field: nine_patch_insets");
        for (var e = root.child; e != null; e = e.next) {
            insets.put(e.name, e.isArray()
                    ? new int[] {e.getInt(0), e.getInt(1), e.getInt(2), e.getInt(3)}
                    : new int[] {e.asInt(), e.asInt(), e.asInt(), e.asInt()});
        }
    }

    /** The nine-patch for a slot, or empty if no art exists for it. */
    public Optional<NinePatch> patch(String slot) {
        return patches.computeIfAbsent(slot, s -> {
            if (!sprites.exists(s)) return Optional.empty();
            var i = insets.getOrDefault(s, new int[] {4, 4, 4, 4});
            return Optional.of(new NinePatch(sprites.get(s), i[0], i[1], i[2], i[3]));
        });
    }

    public boolean has(String slot) {
        return patch(slot).isPresent();
    }

    /** Draws the slot's frame if it exists; returns false so the caller can draw its fallback. */
    public boolean draw(SpriteBatch batch, String slot, float x, float y, float w, float h) {
        var p = patch(slot);
        p.ifPresent(n -> n.draw(batch, x, y, w, h));
        return p.isPresent();
    }

    /** Draws {@code bg_<screen>} stretched over the screen, if it exists. */
    public void background(SpriteBatch batch, String screen, float w, float h) {
        var name = "bg_" + screen;
        if (sprites.exists(name)) batch.draw(sprites.get(name), 0, 0, w, h);
    }
}
