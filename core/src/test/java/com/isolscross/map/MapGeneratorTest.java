// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.run.RunRules;
import com.isolscross.run.SeededRng;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MapGeneratorTest {
    static RunRules rules;

    @BeforeAll
    static void load() throws Exception {
        rules = RunRules.parse(Files.readString(Path.of("..", "assets", "data", "run.json")));
    }

    static List<NodeType> types(List<MapNode> path) {
        return path.stream().map(MapNode::type).toList();
    }

    @Test
    void everyPathOfEveryMapObeysCompositionRules() {
        for (long seed = 0; seed < 500; seed++) {
            var map = MapGenerator.generate(new SeededRng(seed), rules);
            assertTrue(map.starts().size() >= 3 && map.starts().size() <= 4, "starts for seed " + seed);
            assertEquals(1, map.nodes().stream().filter(n -> n.type() == NodeType.BOSS).count());
            assertTrue(map.next(map.boss()).isEmpty());
            for (var n : map.nodes()) {
                for (var m : map.next(n)) assertTrue(m.depth() > n.depth(), "edge must go deeper (acyclic)");
                if (n.type() != NodeType.BOSS) assertFalse(map.next(n).isEmpty(), "dead end at " + n);
            }
            var paths = map.allPaths();
            assertFalse(paths.isEmpty());
            for (var path : paths) {
                var t = types(path);
                assertTrue(MapGenerator.isValidPath(t, rules), "seed " + seed + " path " + t);
                assertTrue(t.size() >= 6 && t.size() <= 8);
                assertEquals(NodeType.COMBAT, t.get(0));
                assertNotEquals(NodeType.ELITE, t.get(1));
                assertEquals(map.boss(), path.get(path.size() - 1));
                assertEquals(1, t.stream().filter(x -> x == NodeType.SHOP).count());
                assertEquals(1, t.stream().filter(x -> x == NodeType.CAMPFIRE).count());
                long combat = t.stream().filter(x -> x == NodeType.COMBAT).count();
                long elite = t.stream().filter(x -> x == NodeType.ELITE).count();
                long chest = t.stream().filter(x -> x == NodeType.CHEST).count();
                assertTrue(combat >= 2 && combat <= 4);
                assertTrue(elite >= 1 && elite <= 2);
                assertTrue(chest <= 1);
            }
        }
    }

    @Test
    void sameSeedGivesSameMap() {
        var a = MapGenerator.generate(new SeededRng(42), rules);
        var b = MapGenerator.generate(new SeededRng(42), rules);
        assertEquals(a.nodes(), b.nodes());
        for (var n : a.nodes()) assertEquals(a.next(n), b.next(n));
    }

    @Test
    void someMapsHaveCrossLinks() {
        int linked = 0;
        for (long seed = 0; seed < 100; seed++) {
            var map = MapGenerator.generate(new SeededRng(seed), rules);
            if (map.allPaths().size() > map.starts().size()) linked++;
        }
        assertTrue(linked > 50, "maps with cross-links: " + linked);
    }

    @Test
    void isValidPathRejectsRuleBreaks() {
        var ok = List.of(NodeType.COMBAT, NodeType.COMBAT, NodeType.ELITE, NodeType.SHOP, NodeType.CAMPFIRE,
                NodeType.BOSS);
        assertTrue(MapGenerator.isValidPath(ok, rules));
        assertFalse(MapGenerator.isValidPath(List.of(NodeType.COMBAT, NodeType.ELITE, NodeType.COMBAT,
                NodeType.SHOP, NodeType.CAMPFIRE, NodeType.BOSS), rules));
        assertFalse(MapGenerator.isValidPath(List.of(NodeType.SHOP, NodeType.COMBAT, NodeType.ELITE,
                NodeType.COMBAT, NodeType.CAMPFIRE, NodeType.BOSS), rules));
        assertFalse(MapGenerator.isValidPath(List.of(NodeType.COMBAT, NodeType.COMBAT, NodeType.ELITE,
                NodeType.SHOP, NodeType.SHOP, NodeType.CAMPFIRE, NodeType.BOSS), rules));
        assertFalse(MapGenerator.isValidPath(List.of(NodeType.COMBAT, NodeType.COMBAT, NodeType.ELITE,
                NodeType.SHOP, NodeType.CAMPFIRE), rules));
    }
}
