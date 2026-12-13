// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.isolscross.puzzle.ActionType;
import com.isolscross.run.DifficultyLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Player settings and first-time flags, persisted in libGDX Preferences: color palette, tooltips on/off,
 * fullscreen, vsync, tutorial done, last difficulty level, and which tooltip topics have been seen.
 */
public final class Settings {
    public static final int WINDOW_WIDTH = 1280;
    public static final int WINDOW_HEIGHT = 720;

    private static final String PALETTE = "palette";
    private static final String TOOLTIPS = "tooltips";
    private static final String FULLSCREEN = "fullscreen";
    private static final String VSYNC = "vsync";
    private static final String TUTORIAL_DONE = "tutorialDone";
    private static final String DIFFICULTY = "difficulty";
    private static final String SEEN_PREFIX = "seen.";
    public static final String VOLUME_MASTER = "volume.master";
    public static final String VOLUME_MUSIC = "volume.music";
    public static final String VOLUME_SFX = "volume.sfx";
    /** Volume settings step in tenths, 0..10. */
    public static final int VOLUME_STEPS = 10;

    private final Preferences prefs;
    private final Map<String, Map<ActionType, Color>> palettes;
    private final List<String> paletteNames;

    public Settings(Preferences prefs, Map<String, Map<ActionType, Color>> palettes) {
        this.prefs = prefs;
        this.palettes = palettes;
        this.paletteNames = new ArrayList<>(palettes.keySet());
        if (!palettes.containsKey(palette())) prefs.putString(PALETTE, paletteNames.get(0)).flush();
        Palette.apply(palettes.get(palette()));
    }

    public String palette() {
        return prefs.getString(PALETTE, paletteNames.get(0));
    }

    public void cyclePalette() {
        int next = (paletteNames.indexOf(palette()) + 1) % paletteNames.size();
        prefs.putString(PALETTE, paletteNames.get(next)).flush();
        Palette.apply(palettes.get(palette()));
    }

    public boolean tooltipsEnabled() {
        return prefs.getBoolean(TOOLTIPS, true);
    }

    public void toggleTooltips() {
        prefs.putBoolean(TOOLTIPS, !tooltipsEnabled()).flush();
    }

    public boolean fullscreen() {
        return prefs.getBoolean(FULLSCREEN, false);
    }

    public void toggleFullscreen(Graphics graphics) {
        prefs.putBoolean(FULLSCREEN, !fullscreen()).flush();
        applyDisplay(graphics);
    }

    public boolean vsync() {
        return prefs.getBoolean(VSYNC, true);
    }

    public void toggleVsync(Graphics graphics) {
        prefs.putBoolean(VSYNC, !vsync()).flush();
        applyDisplay(graphics);
    }

    /** Applies fullscreen and vsync; called at startup and whenever they change. */
    public void applyDisplay(Graphics graphics) {
        if (fullscreen()) graphics.setFullscreenMode(graphics.getDisplayMode());
        else if (graphics.isFullscreen()) graphics.setWindowedMode(WINDOW_WIDTH, WINDOW_HEIGHT);
        graphics.setVSync(vsync());
    }

    /** Every tooltip shows again the next time its topic comes up. */
    public void resetTooltips() {
        for (var key : List.copyOf(prefs.get().keySet())) if (key.startsWith(SEEN_PREFIX)) prefs.remove(key);
        prefs.flush();
    }

    public int volumeStep(String which) {
        return prefs.getInteger(which, which.equals(VOLUME_MUSIC) ? 6 : 8);
    }

    /** Raises a volume one step, wrapping from full back to muted. */
    public void stepVolume(String which) {
        prefs.putInteger(which, (volumeStep(which) + 1) % (VOLUME_STEPS + 1)).flush();
    }

    public float masterVolume() { return volumeStep(VOLUME_MASTER) / (float) VOLUME_STEPS; }
    public float musicVolume() { return volumeStep(VOLUME_MUSIC) / (float) VOLUME_STEPS; }
    public float sfxVolume() { return volumeStep(VOLUME_SFX) / (float) VOLUME_STEPS; }

    public boolean tutorialDone() {
        return prefs.getBoolean(TUTORIAL_DONE, false);
    }

    public void markTutorialDone() {
        prefs.putBoolean(TUTORIAL_DONE, true).flush();
    }

    /** The guided fight runs again on the next new run's first combat. */
    public void resetTutorial() {
        prefs.putBoolean(TUTORIAL_DONE, false).flush();
    }

    /** The level last chosen at run start, preselected next time. */
    public DifficultyLevel difficulty() {
        var name = prefs.getString(DIFFICULTY, DifficultyLevel.DEFAULT.name());
        for (var level : DifficultyLevel.values()) if (level.name().equals(name)) return level;
        return DifficultyLevel.DEFAULT;
    }

    public void setDifficulty(DifficultyLevel level) {
        prefs.putString(DIFFICULTY, level.name()).flush();
    }

    /** True the first time a topic comes up while tooltips are on; marks it seen. */
    public boolean firstSight(String topic) {
        if (!tooltipsEnabled() || prefs.getBoolean(SEEN_PREFIX + topic, false)) return false;
        prefs.putBoolean(SEEN_PREFIX + topic, true).flush();
        return true;
    }
}
