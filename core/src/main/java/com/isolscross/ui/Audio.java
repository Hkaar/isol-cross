// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;
import java.util.Map;

/**
 * Sound effects and music by named slot. A slot plays {@code assets/audio/sfx/<slot>.ogg|.mp3|.wav} (or
 * {@code audio/music/...}); a slot with no file stays silent, so audio can be added one file at a time.
 */
public final class Audio implements Disposable {
    public enum Sfx { TYPE, CORRECT, WRONG, ENEMY_HIT, PLAYER_HIT, HEAL, FAITH, BURN, LOCK, SKILL, POTION, PHASE,
        VICTORY, DEFEAT, GOLD, SELECT }

    public enum Track { MENU, MAP, COMBAT, ELITE, BOSS }

    private static final String[] EXTENSIONS = {"ogg", "mp3", "wav"};

    private final Settings settings;
    private final Map<Sfx, Sound> sounds = new EnumMap<>(Sfx.class);
    private final Map<Track, Music> tracks = new EnumMap<>(Track.class);
    private Track current;
    private boolean ducked;

    public Audio(Settings settings) {
        this.settings = settings;
        for (var s : Sfx.values()) {
            var file = find("audio/sfx/", s);
            if (file != null) sounds.put(s, Gdx.audio.newSound(file));
        }
        for (var t : Track.values()) {
            var file = find("audio/music/", t);
            if (file == null) continue;
            var music = Gdx.audio.newMusic(file);
            music.setLooping(true);
            tracks.put(t, music);
        }
    }

    private static FileHandle find(String dir, Enum<?> slot) {
        for (var ext : EXTENSIONS) {
            var f = Gdx.files.internal(dir + slot.name().toLowerCase() + "." + ext);
            if (f.exists()) return f;
        }
        return null;
    }

    public void play(Sfx sfx) {
        var sound = sounds.get(sfx);
        if (sound != null) sound.play(settings.sfxVolume() * settings.masterVolume());
    }

    /** Switches background music; the same track keeps playing without restarting. */
    public void music(Track track) {
        if (track == current) return;
        var old = tracks.get(current);
        if (old != null) old.stop();
        current = track;
        var music = tracks.get(track);
        if (music != null) {
            applyVolume();
            music.play();
        }
    }

    /** Lowers the music while a pause menu is open. */
    public void duck(boolean on) {
        ducked = on;
        applyVolume();
    }

    /** Re-reads the volume settings. */
    public void applyVolume() {
        var music = tracks.get(current);
        if (music != null) music.setVolume(settings.musicVolume() * settings.masterVolume() * (ducked ? 0.3f : 1f));
    }

    @Override
    public void dispose() {
        sounds.values().forEach(Sound::dispose);
        tracks.values().forEach(Music::dispose);
    }
}
