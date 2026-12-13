// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Immutable floor DAG. Every edge goes to a strictly greater depth, so it is acyclic. */
public final class FloorMap {
    private final List<MapNode> nodes;
    private final List<List<MapNode>> next;
    private final List<MapNode> starts;
    private final MapNode boss;

    /** {@code edges} maps a node id to the ids it leads to; node ids must be 0..n-1 in list order. */
    public FloorMap(List<MapNode> nodes, Map<Integer, List<Integer>> edges) {
        this.nodes = List.copyOf(nodes);
        var adjacency = new ArrayList<List<MapNode>>(nodes.size());
        var startList = new ArrayList<MapNode>();
        MapNode bossNode = null;
        for (var n : this.nodes) {
            if (n.id() != adjacency.size()) throw new IllegalArgumentException("Node ids must be 0..n-1 in order");
            var out = new ArrayList<MapNode>();
            for (int id : edges.getOrDefault(n.id(), List.of())) out.add(this.nodes.get(id));
            adjacency.add(List.copyOf(out));
            if (n.type() == NodeType.BOSS) bossNode = n;
            else if (n.depth() == 0) startList.add(n);
        }
        if (bossNode == null) throw new IllegalArgumentException("Floor map has no boss");
        this.next = List.copyOf(adjacency);
        this.starts = List.copyOf(startList);
        this.boss = bossNode;
    }

    public List<MapNode> nodes() {
        return nodes;
    }

    public List<MapNode> starts() {
        return starts;
    }

    public List<MapNode> next(MapNode node) {
        return next.get(node.id());
    }

    public MapNode boss() {
        return boss;
    }

    /** Every start-to-boss path, each including the boss as its last node. */
    public List<List<MapNode>> allPaths() {
        var out = new ArrayList<List<MapNode>>();
        var stack = new ArrayList<MapNode>();
        for (var s : starts) walk(s, stack, out);
        return out;
    }

    private void walk(MapNode node, List<MapNode> stack, List<List<MapNode>> out) {
        stack.add(node);
        if (node.equals(boss)) out.add(List.copyOf(stack));
        else for (var n : next(node)) walk(n, stack, out);
        stack.remove(stack.size() - 1);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FloorMap m && nodes.equals(m.nodes) && next.equals(m.next);
    }

    @Override
    public int hashCode() {
        return 31 * nodes.hashCode() + next.hashCode();
    }
}
