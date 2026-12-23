package com.example.Scanner.algorithm.bfs;

import com.example.Scanner.algorithm.graph.Edge;

import java.util.List;
import java.util.Map;

/**
 * Output of a breadth-first traversal.
 *
 * @param startNode     node the traversal started from
 * @param order         nodes in the order they were visited
 * @param levels        distance (number of hops) from the start node, per visited node
 * @param levelGroups   visited nodes grouped by level: index 0 is the start node, index 1 its neighbours, ...
 * @param treeEdges     edges used to reach each node for the first time (the BFS tree)
 * @param visitedCount  number of reachable nodes, including the start node
 * @param totalNodes    number of nodes in the whole graph
 * @param unreachable   nodes that cannot be reached from the start node
 */
public record BFSResult(long startNode,
                        List<Long> order,
                        Map<Long, Integer> levels,
                        List<List<Long>> levelGroups,
                        List<Edge> treeEdges,
                        int visitedCount,
                        int totalNodes,
                        List<Long> unreachable) {
}
