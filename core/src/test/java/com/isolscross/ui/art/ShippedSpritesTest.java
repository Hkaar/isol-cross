// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.ActionType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

/** Every required sprite ships, parses, has its stated size, and keeps to a limited palette. */
class ShippedSpritesTest {
    private static final Path DIR = Path.of("..", "assets", "art");

    private static SpriteData load(String name) throws Exception {
        Path file = DIR.resolve(name + ".sprite");
        assertTrue(Files.exists(file), "missing " + file);
        return SpriteData.parse(Files.readString(file));
    }

    private static int[] expectedSize(String name) {
        if (name.startsWith("enemy_")) return new int[] {32, 32};
        if (name.startsWith("tile_")) return new int[] {12, 12};
        if (name.equals(SpriteNames.LOGO)) return new int[] {64, 36};
        if (name.startsWith(SpriteNames.PATTERN_PREFIX)) return new int[] {8, 8};
        return new int[] {16, 16};
    }

    @Test
    void everyRequiredSpriteParsesAtItsSize() throws Exception {
        for (String name : SpriteNames.REQUIRED) {
            SpriteData d = load(name);
            int[] size = expectedSize(name);
            assertEquals(size[0], d.width(), name + " width");
            assertEquals(size[1], d.height(), name + " height");
        }
    }

    @Test
    void noSpriteUsesMoreThanSixteenColors() throws Exception {
        for (String name : SpriteNames.REQUIRED) {
            int colors = load(name).colorCount();
            assertTrue(colors <= 16, name + " uses " + colors + " colors");
        }
    }

    @Test
    void idleFramesAnimateWithoutReshaping() throws Exception {
        for (String name : SpriteNames.ENEMIES) {
            SpriteData a = load(name);
            SpriteData b = load(SpriteNames.idleFrame(name));
            int differing = 0;
            int silhouette = 0;
            for (int y = 0; y < a.height(); y++) {
                for (int x = 0; x < a.width(); x++) {
                    if (a.pixel(x, y) != b.pixel(x, y)) differing++;
                    if (((a.pixel(x, y) & 0xff) == 0) != ((b.pixel(x, y) & 0xff) == 0)) silhouette++;
                }
            }
            assertTrue(differing >= 6, name + " idle frame differs in only " + differing + " pixels");
            assertTrue(differing <= 256, name + " idle frame differs in " + differing + " pixels");
            assertTrue(silhouette <= 40, name + " idle frame moves the silhouette by " + silhouette + " pixels");
        }
    }

    @Test
    void requiredNamesAreUnique() {
        assertEquals(SpriteNames.REQUIRED.size(), new HashSet<>(SpriteNames.REQUIRED).size());
    }

    @Test
    void tintMasksAreWhiteOrNearBlackOnly() throws Exception {
        for (ActionType t : ActionType.values()) {
            for (String name : new String[] {SpriteNames.type(t), SpriteNames.pattern(t)}) {
                SpriteData d = load(name);
                for (int p : d.pixels()) {
                    if ((p & 0xff) == 0) continue;
                    int r = p >>> 24, g = (p >>> 16) & 0xff, b = (p >>> 8) & 0xff;
                    assertTrue(r == g && g == b && (r >= 0xa0 || r <= 0x40), name + String.format(" pixel %08x", p));
                }
            }
        }
    }

    @Test
    void patternsLeaveRoomForLetters() throws Exception {
        for (ActionType t : ActionType.values()) {
            SpriteData d = load(SpriteNames.pattern(t));
            long covered = Arrays.stream(d.pixels()).filter(p -> (p & 0xff) != 0).count();
            double coverage = covered / (double) d.pixels().length;
            assertTrue(coverage >= 0.2 && coverage <= 0.4, SpriteNames.pattern(t) + " coverage " + coverage);
        }
    }

    @Test
    void typeBadgeIsALightDiscWithTransparentCorners() throws Exception {
        SpriteData d = load(SpriteNames.TYPE_BADGE);
        assertEquals(0xfef8d9ff, d.pixel(8, 8));
        assertEquals(0x33202eff, d.pixel(8, 0));
        assertEquals(0, d.pixel(0, 0) & 0xff);
        assertEquals(0, d.pixel(15, 15) & 0xff);
    }

    @Test
    void gameIdsMapToRequiredNames() {
        assertEquals("enemy_the_last_bishop", SpriteNames.enemy("the_last_bishop"));
        assertEquals("enemy_the_last_bishop_3", SpriteNames.enemy("the_last_bishop", 3));
        assertEquals("potion_mana", SpriteNames.potion(PotionType.MANA));
        assertEquals("item_saints_knucklebone", SpriteNames.item(ItemId.SAINTS_KNUCKLEBONE));
        assertEquals("skill_cross_slash", SpriteNames.skill(SkillId.CROSS_SLASH));
        assertEquals("type_attack", SpriteNames.type(ActionType.ATTACK));
        assertEquals("type_recover", SpriteNames.type(ActionType.RECOVER));
        assertEquals("pattern_mana", SpriteNames.pattern(ActionType.MANA));
        for (int phase = 1; phase <= 3; phase++) {
            assertTrue(SpriteNames.REQUIRED.contains(SpriteNames.enemy("the_last_bishop", phase)));
        }
    }

    @Test
    void everyShippedEnemyHasAPortrait() throws Exception {
        JsonValue enemies = new JsonReader().parse(Files.readString(Path.of("..", "assets", "data", "enemies.json")));
        for (JsonValue e = enemies.child; e != null; e = e.next) {
            assertTrue(SpriteNames.REQUIRED.contains(SpriteNames.enemy(e.name)), e.name);
        }
    }
}
