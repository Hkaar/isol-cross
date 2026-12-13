// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import com.isolscross.ui.Audio;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Writes the generated UI frames, backgrounds, sound effects and music under {@code assets/}. */
public final class AssetGen {
    private AssetGen() {}

    public static void main(String[] args) throws IOException {
        var assets = Path.of("assets");
        var art = assets.resolve("art");
        Files.createDirectories(art);
        for (var slot : UiFrames.SLOTS) ImageIO.write(HolyPalette.remap(UiFrames.render(slot)), "png", art.resolve(slot + ".png").toFile());
        for (var screen : Backgrounds.SCREENS) {
            ImageIO.write(Backgrounds.render(screen), "png", art.resolve("bg_" + screen + ".png").toFile());
        }
        for (var sfx : Audio.Sfx.values()) {
            Wav.write(assets.resolve("audio/sfx").resolve(sfx.name().toLowerCase(Locale.ROOT) + ".wav"), Synth.sfx(sfx));
        }
        for (var track : Audio.Track.values()) {
            Wav.write(
                    assets.resolve("audio/music").resolve(track.name().toLowerCase(Locale.ROOT) + ".wav"),
                    Synth.track(track));
        }
    }
}
