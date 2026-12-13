// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import com.isolscross.ui.art.SpriteData;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Converts the raw UI and VFX packs (git-ignored under {@code incoming/}) into the PNGs the game
 * loads from {@code assets/art/}, snapping UI art and every {@code .sprite} onto {@link HolyPalette} (the
 * VFX pack's colours). VFX sheets are copied unchanged and never scaled. Finally renders the restyled
 * {@code icon.sprite} to the window icons ({@code lwjgl3/src/main/resources/icon*.png}) and the installer
 * icons ({@code lwjgl3/icons/logo.png/.ico/.icns}). Run from the repo root.
 */
public final class PackImport {
    private PackImport() {}

    private static final Path UI = Path.of("incoming/ui-pack");
    private static final Path VFX = Path.of("incoming/vfx");
    private static final int BUTTON_W = 96;

    public static void main(String[] args) throws IOException {
        var art = Path.of("assets/art");
        Files.createDirectories(art);

        var buttons = find(UI, "manaSoulButtonB-Sheet.png");
        write(art, "ui_panel", whole(find(UI, "manaSoul9SlicesB-Sheet.png")));
        write(art, "ui_button", crop(buttons, 2, BUTTON_W));
        write(art, "ui_button_active", crop(buttons, 0, BUTTON_W));
        write(art, "ui_button_disabled", crop(buttons, 3, BUTTON_W));
        write(art, "ui_banner", whole(find(UI, "manaSoulHeaderA-Sheet.png")));
        write(art, "ui_bar_frame", whole(find(UI, "barB-Sheet.png")));
        write(art, "ui_frame_empty", crop(find(UI, "emptyFrame-Sheet.png"), 0, 32));
        write(art, "ui_frame_weapon", crop(find(UI, "weaponFrame-Sheet.png"), 0, 32));
        write(art, "ui_frame_armor", crop(find(UI, "chestFrame-Sheet.png"), 0, 32));
        write(art, "ui_frame_accessory", crop(find(UI, "neckFrame-Sheet.png"), 0, 32));
        write(art, "ui_arrow_down", crop(find(UI, "downArrow-Sheet.png"), 0, 14));

        vfx(art, "vfx_heal", "Heal");
        vfx(art, "vfx_heavens_fury", "HeavensFury");
        vfx(art, "vfx_holy_nova", "HolyNova");
        vfx(art, "vfx_holy_shield", "HolyShield");
        vfx(art, "vfx_holy_slash_a", "HolySlash_A");
        vfx(art, "vfx_holy_slash_b", "HolySlash_B");
        vfx(art, "vfx_holy_slash_c", "HolySlash_C");
        vfx(art, "vfx_smite", "Smite");
        vfx(art, "vfx_sword_of_justice", "SwordOfJustice");
        restyleSprites(art);
        writeAppIcons();
    }

    private static final String[] ICNS_TYPES = {"ic07", "ic08", "ic09", "ic10", "ic11", "ic12", "ic13", "ic14"};
    private static final int[] ICNS_SIZES = {128, 256, 512, 1024, 32, 64, 256, 512};
    private static final int[] ICO_SIZES = {16, 32, 64, 128, 256};

    /** Renders {@code assets/art/icon.sprite} to the window PNGs and the installer PNG/ICO/ICNS. */
    private static void writeAppIcons() throws IOException {
        var sprite = SpriteData.parse(Files.readString(Path.of("assets/art/icon.sprite")));
        var img = new BufferedImage(sprite.width(), sprite.height(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < sprite.height(); y++) {
            for (int x = 0; x < sprite.width(); x++) {
                int p = sprite.pixel(x, y);
                img.setRGB(x, y, (p & 0xff) << 24 | (p >>> 8));
            }
        }

        var resources = Path.of("lwjgl3/src/main/resources");
        for (int size : new int[] {16, 32, 64, 128}) {
            Files.write(resources.resolve("icon" + size + ".png"), png(img, size));
        }
        var icons = Path.of("lwjgl3/icons");
        Files.createDirectories(icons);
        Files.write(icons.resolve("logo.png"), png(img, 128));

        // ICO: little-endian header + 16-byte directory entries, then PNG-embedded images.
        var icoPngs = new byte[ICO_SIZES.length][];
        int icoLen = 6 + 16 * ICO_SIZES.length;
        for (int i = 0; i < ICO_SIZES.length; i++) {
            icoPngs[i] = png(img, ICO_SIZES[i]);
            icoLen += icoPngs[i].length;
        }
        var ico = ByteBuffer.allocate(icoLen).order(ByteOrder.LITTLE_ENDIAN);
        ico.putShort((short) 0).putShort((short) 1).putShort((short) ICO_SIZES.length);
        int offset = 6 + 16 * ICO_SIZES.length;
        for (int i = 0; i < ICO_SIZES.length; i++) {
            byte dim = (byte) (ICO_SIZES[i] == 256 ? 0 : ICO_SIZES[i]);
            ico.put(dim).put(dim).put((byte) 0).put((byte) 0);
            ico.putShort((short) 1).putShort((short) 32);
            ico.putInt(icoPngs[i].length).putInt(offset);
            offset += icoPngs[i].length;
        }
        for (var bytes : icoPngs) ico.put(bytes);
        Files.write(icons.resolve("logo.ico"), ico.array());

        // ICNS: big-endian; every length includes its own 8-byte type+length header.
        var icnsPngs = new byte[ICNS_TYPES.length][];
        int tocLen = 8 + 8 * ICNS_TYPES.length;
        int icnsLen = 8 + tocLen;
        for (int i = 0; i < ICNS_TYPES.length; i++) {
            icnsPngs[i] = png(img, ICNS_SIZES[i]);
            icnsLen += 8 + icnsPngs[i].length;
        }
        var icns = ByteBuffer.allocate(icnsLen);
        icns.put(ascii("icns")).putInt(icnsLen);
        icns.put(ascii("TOC ")).putInt(tocLen);
        for (int i = 0; i < ICNS_TYPES.length; i++) {
            icns.put(ascii(ICNS_TYPES[i])).putInt(8 + icnsPngs[i].length);
        }
        for (int i = 0; i < ICNS_TYPES.length; i++) {
            icns.put(ascii(ICNS_TYPES[i])).putInt(8 + icnsPngs[i].length).put(icnsPngs[i]);
        }
        Files.write(icons.resolve("logo.icns"), icns.array());
    }

    /** PNG bytes of {@code src} scaled nearest-neighbour to {@code size}×{@code size}. */
    private static byte[] png(BufferedImage src, int size) throws IOException {
        var out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                out.setRGB(x, y, src.getRGB(x * src.getWidth() / size, y * src.getHeight() / size));
            }
        }
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(out, "png", bytes);
        return bytes.toByteArray();
    }

    private static byte[] ascii(String fourCc) {
        return fourCc.getBytes(StandardCharsets.US_ASCII);
    }

    /**
     * Snaps each hand-authored {@code .sprite}'s palette header with {@link HolyPalette#snapAll}, so
     * distinct shades stay distinct, except the {@code type_*} and {@code pattern_*} tint masks, which
     * must stay white/grey for runtime tinting.
     */
    private static void restyleSprites(Path art) throws IOException {
        List<Path> sprites;
        try (Stream<Path> files = Files.list(art)) {
            sprites = files.filter(p -> {
                var n = p.getFileName().toString();
                return n.endsWith(".sprite") && !n.startsWith("type_") && !n.startsWith("pattern_");
            }).sorted().toList();
        }
        for (var file : sprites) {
            var lines = Files.readString(file).split("\n", -1);
            var keys = new ArrayList<Integer>();
            for (int i = 0; i < lines.length && !lines[i].isBlank(); i++) {
                var line = lines[i];
                if (line.startsWith("#") || line.length() < 8 || line.charAt(1) != '=') continue;
                keys.add(i);
            }
            var mapped = HolyPalette.snapAll(keys.stream().map(i -> rgb(lines[i])).toList());
            for (int i : keys) {
                var hex = lines[i].substring(2).trim();
                lines[i] = lines[i].substring(0, 2) + String.format("%06x", mapped.get(rgb(lines[i]))) + hex.substring(6);
            }
            Files.writeString(file, String.join("\n", lines));
        }
    }

    private static int rgb(String keyLine) {
        return Integer.parseInt(keyLine.substring(2).trim().substring(0, 6), 16);
    }

    private static void vfx(Path art, String out, String dir) throws IOException {
        var src = VFX.resolve(dir).resolve("Spritesheet").resolve(dir + "_spritesheet.png");
        Files.copy(src, art.resolve(out + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static void write(Path art, String name, BufferedImage img) throws IOException {
        ImageIO.write(HolyPalette.remap(img), "png", art.resolve(name + ".png").toFile());
    }

    private static BufferedImage whole(Path file) throws IOException {
        return ImageIO.read(file.toFile());
    }

    /** Frame {@code index} of a one-row sheet whose frames are {@code frameW} wide. */
    private static BufferedImage crop(Path file, int index, int frameW) throws IOException {
        var sheet = whole(file);
        return sheet.getSubimage(index * frameW, 0, frameW, sheet.getHeight());
    }

    /** The single file in {@code dir} whose name ends with {@code suffix} (source names carry a date prefix). */
    private static Path find(Path dir, String suffix) throws IOException {
        List<Path> hits;
        try (Stream<Path> files = Files.list(dir)) {
            hits = files.filter(p -> p.getFileName().toString().endsWith(suffix)).toList();
        }
        if (hits.size() != 1) {
            throw new IllegalStateException("Expected exactly one *" + suffix + " in " + dir + ", found " + hits);
        }
        return hits.get(0);
    }
}
