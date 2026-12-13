// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.map;

import com.isolscross.run.RunRules;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;

/** Floor DAG generation within the spec §4.1 composition limits. */
public final class MapGenerator {
    private static final int MAX_CHAIN_ATTEMPTS = 10_000;

    private MapGenerator() {}

    /**
     * Builds independent valid chains that all feed the boss, then adds cross-links from depth d
     * of one chain to depth d+1 of a neighbouring chain, keeping a link only if every
     * start-to-boss path stays valid.
     */
    public static FloorMap generate(SeededRng rng, RunRules rules) {
        var m = rules.map();
        int pathCount = m.paths().roll(rng);
        var chains = new ArrayList<List<NodeType>>();
        for (int p = 0; p < pathCount; p++) chains.add(generateChain(rng, rules));

        var nodes = new ArrayList<MapNode>();
        var ids = new ArrayList<int[]>();
        int longest = 0;
        for (int p = 0; p < pathCount; p++) {
            var chain = chains.get(p);
            var chainIds = new int[chain.size()];
            for (int d = 0; d < chain.size(); d++) {
                chainIds[d] = nodes.size();
                nodes.add(new MapNode(nodes.size(), chain.get(d), p, d));
            }
            ids.add(chainIds);
            longest = Math.max(longest, chain.size());
        }
        var boss = new MapNode(nodes.size(), NodeType.BOSS, -1, longest);
        nodes.add(boss);

        var edges = new HashMap<Integer, List<Integer>>();
        for (var chainIds : ids) {
            for (int d = 0; d < chainIds.length; d++) {
                int to = d + 1 < chainIds.length ? chainIds[d + 1] : boss.id();
                edges.computeIfAbsent(chainIds[d], k -> new ArrayList<>()).add(to);
            }
        }

        var candidates = new ArrayList<int[]>();
        for (int p = 0; p + 1 < pathCount; p++) {
            for (int[] pair : new int[][] {{p, p + 1}, {p + 1, p}}) {
                int[] from = ids.get(pair[0]);
                int[] to = ids.get(pair[1]);
                for (int d = 0; d < from.length && d + 1 < to.length; d++) {
                    candidates.add(new int[] {from[d], to[d + 1], to[d], d + 1 < from.length ? from[d + 1] : -1});
                }
            }
        }
        rng.shuffle(candidates);

        int added = 0;
        for (var c : candidates) {
            if (added >= m.maxCrossLinks()) break;
            // A link and its mirror would cross in an X; keep the map drawable.
            if (c[3] >= 0 && edges.get(c[2]).contains(c[3])) continue;
            var out = edges.get(c[0]);
            out.add(c[1]);
            if (allPathsValid(new FloorMap(nodes, edges), rules)) added++;
            else out.remove(out.size() - 1);
        }
        return new FloorMap(nodes, edges);
    }

    public static boolean isValidPath(List<NodeType> types, RunRules rules) {
        var m = rules.map();
        if (!m.pathNodes().contains(types.size())) return false;
        if (types.get(types.size() - 1) != NodeType.BOSS || types.get(0) != NodeType.COMBAT) return false;
        var counts = new EnumMap<NodeType, Integer>(NodeType.class);
        for (int i = 0; i < types.size(); i++) {
            var t = types.get(i);
            if (t == NodeType.ELITE && i < m.eliteMinIndex()) return false;
            counts.merge(t, 1, Integer::sum);
        }
        return counts.getOrDefault(NodeType.BOSS, 0) == 1
                && m.combat().contains(counts.getOrDefault(NodeType.COMBAT, 0))
                && m.elite().contains(counts.getOrDefault(NodeType.ELITE, 0))
                && m.shop().contains(counts.getOrDefault(NodeType.SHOP, 0))
                && m.campfire().contains(counts.getOrDefault(NodeType.CAMPFIRE, 0))
                && m.chest().contains(counts.getOrDefault(NodeType.CHEST, 0));
    }

    private static boolean allPathsValid(FloorMap map, RunRules rules) {
        for (var path : map.allPaths()) {
            if (!isValidPath(path.stream().map(MapNode::type).toList(), rules)) return false;
        }
        return true;
    }

    /** One chain without the boss: COMBAT first, the rest a shuffled valid multiset. */
    private static List<NodeType> generateChain(SeededRng rng, RunRules rules) {
        var m = rules.map();
        for (int attempt = 0; attempt < MAX_CHAIN_ATTEMPTS; attempt++) {
            var rest = new ArrayList<NodeType>();
            addN(rest, NodeType.COMBAT, m.combat().roll(rng) - 1);
            addN(rest, NodeType.ELITE, m.elite().roll(rng));
            addN(rest, NodeType.SHOP, m.shop().roll(rng));
            addN(rest, NodeType.CAMPFIRE, m.campfire().roll(rng));
            addN(rest, NodeType.CHEST, m.chest().roll(rng));
            rng.shuffle(rest);
            var chain = new ArrayList<NodeType>();
            chain.add(NodeType.COMBAT);
            chain.addAll(rest);
            var withBoss = new ArrayList<>(chain);
            withBoss.add(NodeType.BOSS);
            if (isValidPath(withBoss, rules)) return List.copyOf(chain);
        }
        throw new IllegalStateException("Map rules admit no valid path");
    }

    private static void addN(List<NodeType> list, NodeType t, int n) {
        for (int i = 0; i < n; i++) list.add(t);
    }
}
