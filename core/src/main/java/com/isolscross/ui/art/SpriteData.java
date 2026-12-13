// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A hand-authored pixel sprite. Text format:
 *
 * <pre>
 * # comment lines are allowed in the header
 * k=0f0b14
 * w=efe6cf80
 *
 * ..kk..
 * .kwwk.
 * </pre>
 *
 * The header maps single characters to RGB or RGBA hex; {@code .} is always transparent and can't
 * be redefined. A blank line ends the header; every following non-blank line is a pixel row, and
 * all rows must be the same width. Pixels are RGBA8888, row-major from the top-left, which is the
 * layout {@code Pixmap.drawPixel} expects.
 */
public record SpriteData(int width, int height, int[] pixels) {
    public static final char TRANSPARENT = '.';

    public int pixel(int x, int y) {
        return pixels[y * width + x];
    }

    public int colorCount() {
        return (int) Arrays.stream(pixels).filter(p -> (p & 0xff) != 0).distinct().count();
    }

    public static SpriteData parse(String text) {
        String[] lines = text.replace("\r", "").split("\n", -1);
        Map<Character, Integer> palette = new HashMap<>();
        int i = 0;
        for (; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty()) {
                if (!palette.isEmpty()) break;
                continue;
            }
            if (line.startsWith("#")) continue;
            palette.putAll(paletteEntry(line, i + 1, palette));
        }
        if (palette.isEmpty()) throw new IllegalArgumentException("Sprite has no palette header");

        List<String> rows = new ArrayList<>();
        int width = -1;
        for (; i < lines.length; i++) {
            String row = lines[i].strip();
            if (row.isEmpty()) continue;
            if (width < 0) width = row.length();
            else if (row.length() != width) {
                throw new IllegalArgumentException("Sprite row " + (rows.size() + 1) + " (line " + (i + 1)
                        + ") is " + row.length() + " pixels wide; expected " + width);
            }
            rows.add(row);
        }
        if (rows.isEmpty()) throw new IllegalArgumentException("Sprite has no pixel rows");

        int[] pixels = new int[width * rows.size()];
        for (int y = 0; y < rows.size(); y++) {
            String row = rows.get(y);
            for (int x = 0; x < width; x++) {
                char c = row.charAt(x);
                if (c == TRANSPARENT) continue;
                Integer color = palette.get(c);
                if (color == null) {
                    throw new IllegalArgumentException("Sprite row " + (y + 1) + " uses unknown palette char '"
                            + c + "' at column " + (x + 1));
                }
                pixels[y * width + x] = color;
            }
        }
        return new SpriteData(width, rows.size(), pixels);
    }

    private static Map<Character, Integer> paletteEntry(String line, int lineNo, Map<Character, Integer> palette) {
        if (line.length() < 3 || line.charAt(1) != '=') {
            throw new IllegalArgumentException("Bad palette entry at line " + lineNo + ": '" + line + "' (expected c=RRGGBB[AA])");
        }
        char c = line.charAt(0);
        if (c == TRANSPARENT) throw new IllegalArgumentException("Palette can't redefine '.' (line " + lineNo + ")");
        if (palette.containsKey(c)) throw new IllegalArgumentException("Palette char '" + c + "' defined twice (line " + lineNo + ")");
        String hex = line.substring(2).strip();
        if ((hex.length() != 6 && hex.length() != 8) || !hex.chars().allMatch(h -> Character.digit(h, 16) >= 0)) {
            throw new IllegalArgumentException("Bad color '" + hex + "' for '" + c + "' at line " + lineNo);
        }
        long value = Long.parseLong(hex, 16);
        int rgba = hex.length() == 6 ? (int) ((value << 8) | 0xff) : (int) value;
        return Map.of(c, rgba);
    }
}
