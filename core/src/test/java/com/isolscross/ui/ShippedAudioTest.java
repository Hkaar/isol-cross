// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.Locale;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;

/** Every sound slot ships a 16-bit mono 22.05 kHz wav of a sensible length, and music loops without a click. */
class ShippedAudioTest {
    private static final Path AUDIO = Path.of("..", "assets", "audio");
    private static final int SEAM_LIMIT = 2000;

    private record Clip(AudioFormat format, double seconds, short first, short last) {}

    private static Clip read(Path file) throws Exception {
        assertTrue(file.toFile().exists(), "missing " + file);
        try (var in = AudioSystem.getAudioInputStream(new File(file.toString()))) {
            var format = in.getFormat();
            var bytes = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            assertEquals(16, format.getSampleSizeInBits(), file.toString());
            assertEquals(1, format.getChannels(), file.toString());
            assertEquals(22050f, format.getSampleRate(), file.toString());
            int n = bytes.limit() / 2;
            return new Clip(format, (double) n / format.getSampleRate(), bytes.getShort(0), bytes.getShort((n - 1) * 2));
        }
    }

    @Test
    void everySoundEffectShips() throws Exception {
        for (var sfx : Audio.Sfx.values()) {
            var clip = read(AUDIO.resolve("sfx").resolve(sfx.name().toLowerCase(Locale.ROOT) + ".wav"));
            assertTrue(clip.seconds() > 0.02 && clip.seconds() <= 1.5, sfx + " lasts " + clip.seconds() + " s");
        }
    }

    @Test
    void everyTrackShipsAndLoopsWithoutAClick() throws Exception {
        for (var track : Audio.Track.values()) {
            var clip = read(AUDIO.resolve("music").resolve(track.name().toLowerCase(Locale.ROOT) + ".wav"));
            assertTrue(clip.seconds() >= 10 && clip.seconds() <= 40, track + " lasts " + clip.seconds() + " s");
            assertTrue(Math.abs(clip.first()) <= SEAM_LIMIT, track + " starts at " + clip.first());
            assertTrue(Math.abs(clip.last()) <= SEAM_LIMIT, track + " ends at " + clip.last());
        }
    }
}
