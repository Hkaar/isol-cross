// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** Canonical 16-bit mono PCM wav: the JDK cannot encode Ogg, and libGDX loads wav. */
final class Wav {
    private Wav() {}

    static void write(Path file, short[] samples) throws IOException {
        var bytes = ByteBuffer.allocate(samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (short s : samples) bytes.putShort(s);
        var format = new AudioFormat(Synth.RATE, 16, 1, true, false);
        var stream = new AudioInputStream(new ByteArrayInputStream(bytes.array()), format, samples.length);
        Files.createDirectories(file.getParent());
        AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file.toFile());
    }
}
