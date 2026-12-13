// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.isolscross.combat.BrainFreezeRule;
import com.isolscross.combat.CombatEvent;
import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.GameData;
import com.isolscross.combat.PotionType;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.map.NodeType;
import com.isolscross.puzzle.ActionType;
import com.isolscross.run.DifficultyLevel;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;

/** Screens build string keys from enums and data ids; a missing key crashes at runtime. */
class StringsTest {
    @Test
    void everyDynamicKeyExists() throws Exception {
        var props = new Properties();
        props.load(new StringReader(Files.readString(Path.of("../assets/i18n/strings.properties"))));
        var keys = new ArrayList<String>();
        for (var i : ItemId.values()) {
            keys.addAll(List.of("item." + i, "item.desc." + i, "tip." + (i.isRelic() ? "relic." : "item.") + i));
        }
        for (var s : SkillId.values()) {
            keys.addAll(List.of("skill." + s, "skill.short." + s, "skill.desc." + s, "tip.skill." + s));
        }
        for (var i : Inscription.values()) keys.add("inscription." + i);
        for (var p : PotionType.values()) keys.addAll(List.of("potion." + p, "potion.desc." + p, "log.potion." + p));
        for (var n : NodeType.values()) keys.addAll(List.of("node." + n, "tip.node." + n));
        for (var a : ActionType.values()) keys.addAll(List.of("action." + a, "unit." + a, "log." + a));
        for (var e : BrainFreezeRule.Effect.values()) keys.add("log.blasphemy." + e);
        for (var r : CombatEvent.SkillFailed.Reason.values()) keys.add("log.skillFailed." + r);
        for (var r : CombatEvent.HintFailed.Reason.values()) keys.add("log.hintFailed." + r);
        for (var d : DifficultyLevel.values()) keys.addAll(List.of("difficulty." + d, "difficulty.desc." + d));
        var enemies = GameData.parseEnemies(Files.readString(Path.of("../assets/data/enemies.json")));
        for (var e : enemies.values()) {
            keys.add("enemy." + e.id());
            if (e.tier() == EnemyTier.BOSS) {
                for (int phase = 1; phase <= e.phases().size(); phase++) keys.add("trait." + e.id() + "." + phase);
            } else {
                keys.add("trait." + e.id());
            }
        }
        var palettes = Palette.parseSets(Files.readString(Path.of("../assets/data/palettes.json")));
        for (var name : palettes.keySet()) keys.add("palette." + name);
        for (int step = 0; step < 4; step++) keys.add("tutorial." + step);
        var missing = keys.stream().filter(k -> !props.containsKey(k)).toList();
        assertEquals(List.of(), missing);
    }
}
