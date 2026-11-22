package com.isolscross.ui.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import java.nio.file.Files;
import java.nio.file.Path;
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
    void requiredNamesAreUnique() {
        assertEquals(SpriteNames.REQUIRED.size(), new HashSet<>(SpriteNames.REQUIRED).size());
    }

    @Test
    void gameIdsMapToRequiredNames() {
        assertEquals("enemy_the_last_bishop", SpriteNames.enemy("the_last_bishop"));
        assertEquals("enemy_the_last_bishop_3", SpriteNames.enemy("the_last_bishop", 3));
        assertEquals("potion_mana", SpriteNames.potion(PotionType.MANA));
        assertEquals("item_saints_knucklebone", SpriteNames.item(ItemId.SAINTS_KNUCKLEBONE));
        assertEquals("skill_cross_slash", SpriteNames.skill(SkillId.CROSS_SLASH));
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
