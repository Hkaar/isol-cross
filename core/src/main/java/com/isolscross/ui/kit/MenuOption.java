// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.math.Rectangle;

/** One selectable row or button; {@code bounds} is filled in by layout each frame. */
public record MenuOption(String label, boolean enabled, Runnable action, Rectangle bounds) {}
