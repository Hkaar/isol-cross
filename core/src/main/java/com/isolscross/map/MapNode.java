// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.map;

/**
 * One map node. {@code path} is the generated chain it belongs to and {@code depth} its index
 * along that chain; the boss has path -1 and a depth one past the longest chain.
 */
public record MapNode(int id, NodeType type, int path, int depth) {}
