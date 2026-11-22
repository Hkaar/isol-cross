package com.isolscross.map;

/**
 * One map node. {@code path} is the generated chain it belongs to and {@code depth} its index
 * along that chain; the boss has path -1 and a depth one past the longest chain.
 */
public record MapNode(int id, NodeType type, int path, int depth) {}
