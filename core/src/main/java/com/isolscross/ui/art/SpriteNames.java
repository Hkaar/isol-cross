// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.ActionType;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Sprite names shipped in {@code assets/art/}, and the mapping from game ids to them. */
public final class SpriteNames {
    private SpriteNames() {}

    public static final String LOGO = "logo";
    public static final String NODE_COMBAT = "node_combat";
    public static final String NODE_ELITE = "node_elite";
    public static final String NODE_SHOP = "node_shop";
    public static final String NODE_CAMPFIRE = "node_campfire";
    public static final String NODE_CHEST = "node_chest";
    public static final String NODE_BOSS = "node_boss";
    public static final String TILE_BURN = "tile_burn";
    public static final String TILE_LOCK = "tile_lock";
    public static final String TILE_CRITICAL = "tile_critical";
    /** Light round badge, 16×16, drawn untinted behind a {@link #type} glyph. */
    public static final String TYPE_BADGE = "type_badge";
    public static final String ICON_HP = "icon_hp";
    public static final String ICON_FAITH = "icon_faith";
    public static final String ICON_SHIELD = "icon_shield";
    public static final String ICON_GOLD = "icon_gold";
    /** A candle: the combat Hint button. */
    public static final String ICON_HINT = "icon_hint";
    public static final String PATTERN_PREFIX = "pattern_";
    /** Empty top-bar slot frame, 32×32; the per-slot frames also carry the item silhouette. */
    public static final String FRAME_EMPTY = "ui_frame_empty";
    /** Tip "continue" arrow, 14×21. */
    public static final String ARROW_DOWN = "ui_arrow_down";

    public static final List<String> ENEMIES = List.of(
            "enemy_bone_acolyte",
            "enemy_hollow_pilgrim",
            "enemy_whispering_shade",
            "enemy_taunting_gargoyle",
            "enemy_fallen_censor",
            "enemy_heretic_scribe",
            "enemy_mimic",
            "enemy_the_last_bishop",
            "enemy_the_last_bishop_2",
            "enemy_the_last_bishop_3");

    /** Second idle frame of a portrait: same size and silhouette, small animated details. */
    public static String idleFrame(String portrait) {
        return portrait + "_f2";
    }

    public static final List<String> ENEMY_IDLE_FRAMES =
            ENEMIES.stream().map(SpriteNames::idleFrame).toList();

    public static final List<String> NODES =
            List.of(NODE_COMBAT, NODE_ELITE, NODE_SHOP, NODE_CAMPFIRE, NODE_CHEST, NODE_BOSS);

    public static final List<String> TILES = List.of(TILE_BURN, TILE_LOCK, TILE_CRITICAL);

    public static final List<String> HUD_ICONS = List.of(ICON_HP, ICON_FAITH, ICON_SHIELD, ICON_GOLD, ICON_HINT);

    public static final List<String> REQUIRED = Stream.of(
                    ENEMIES.stream(),
                    ENEMY_IDLE_FRAMES.stream(),
                    NODES.stream(),
                    Arrays.stream(ItemId.values()).map(SpriteNames::item),
                    Arrays.stream(SkillId.values()).map(SpriteNames::skill),
                    Arrays.stream(PotionType.values()).map(SpriteNames::potion),
                    TILES.stream(),
                    Stream.of(TYPE_BADGE),
                    Arrays.stream(ActionType.values()).map(SpriteNames::type),
                    Arrays.stream(ActionType.values()).map(SpriteNames::pattern),
                    HUD_ICONS.stream(),
                    Stream.of(LOGO))
            .flatMap(s -> s)
            .toList();

    /**
     * White tint mask, 16×16, drawn over {@link #TYPE_BADGE} multiplied by the palette color for
     * the type.
     */
    public static String type(ActionType t) {
        return "type_" + t.name().toLowerCase(Locale.ROOT);
    }

    /**
     * White tint mask, 8×8, tiling seamlessly (its texture uses Repeat wrap). The pattern carries
     * the type's meaning without color: hatching = attack, dots = recover, waves = mana.
     */
    public static String pattern(ActionType t) {
        return PATTERN_PREFIX + t.name().toLowerCase(Locale.ROOT);
    }

    /** {@code enemyId} as in enemies.json, e.g. {@code the_last_bishop}; {@code phase} is 1-based. */
    public static String enemy(String enemyId, int phase) {
        return phase <= 1 ? "enemy_" + enemyId : "enemy_" + enemyId + "_" + phase;
    }

    public static String enemy(String enemyId) {
        return enemy(enemyId, 1);
    }

    public static String item(ItemId id) {
        return "item_" + id.name().toLowerCase(Locale.ROOT);
    }

    public static String skill(SkillId id) {
        return "skill_" + id.name().toLowerCase(Locale.ROOT);
    }

    public static String potion(PotionType type) {
        return "potion_" + type.name().toLowerCase(Locale.ROOT);
    }

    /** Empty equipment slot frame with the slot's silhouette: {@code ui_frame_<slot>}. */
    public static String frame(com.isolscross.items.EquipSlot slot) {
        return "ui_frame_" + slot.name().toLowerCase(Locale.ROOT);
    }

    /** Sprite of the one item that fits {@code slot}, shown as a ghost in an empty slot. */
    public static String equipSlot(com.isolscross.items.EquipSlot slot) {
        for (var id : ItemId.values()) {
            if (id.slot() == slot) return item(id);
        }
        throw new IllegalArgumentException("No item for slot " + slot);
    }
}
