package com.example.Scanner.algorithm.dfs;

import com.example.Scanner.algorithm.graph.Edge;

import java.util.List;
import java.util.Map;

/**
 * Output of a depth-first traversal.
 *
 * @param startNode    node the traversal started from
 * @param order        nodes in the order they were first explored
 * @param depths       depth of each visited node in the DFS tree (start node = 0)
 * @param treeEdges    edges used to reach each node for the first time (the DFS tree)
 * @param maxDepth     deepest point reached
 * @param visitedCount number of reachable nodes, including the start node
 * @param totalNodes   number of nodes in the whole graph
 */
public record DFSResult(long startNode,
                        List<Long> order,
                        Map<Long, Integer> depths,
                        List<Edge> treeEdges,
                        int maxDepth,
                        int visitedCount,
                        int totalNodes) {
}
