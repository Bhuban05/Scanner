package com.example.Scanner.algorithm.bfs;

import com.example.Scanner.algorithm.graph.Edge;
import com.example.Scanner.algorithm.graph.NetworkGraph;

import java.util.*;

/**
 * Algorithm 1: Breadth-First Search over the network graph.
 *
 * <p><b>How it works:</b> start at one node and put it in a FIFO queue. Repeatedly take the node at
 * the front of the queue, and add each neighbour that has not been seen yet to the back of the
 * queue, one hop further away than the current node. Because the queue is first-in first-out,
 * all nodes 1 hop away are visited before any node 2 hops away, and so on: the network is explored
 * level by level, and each node's level is its shortest hop count from the start.
 *
 * <p><b>Time:</b> O(V + E), since every node is queued once and every edge is checked twice
 * (once from each end). <b>Space:</b> O(V) for the queue, the visited set and the level map.
 */
public final class BFSNetworkTraversal {

    public BFSResult traverse(NetworkGraph graph, long start) {
        if (!graph.hasNode(start)) {
            throw new IllegalArgumentException("Start node " + start + " is not in the graph");
        }
        Map<Long, Integer> levels = new LinkedHashMap<>();
        List<Long> order = new ArrayList<>();
        List<Edge> treeEdges = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>();

        levels.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            long current = queue.poll();
            order.add(current);
            for (long next : graph.neighbours(current)) {
                if (!levels.containsKey(next)) {
                    levels.put(next, levels.get(current) + 1);
                    treeEdges.add(new Edge(current, next));
                    queue.add(next);
                }
            }
        }

        List<List<Long>> groups = new ArrayList<>();
        for (long node : order) {
            int level = levels.get(node);
            if (groups.size() == level) {
                groups.add(new ArrayList<>());
            }
            groups.get(level).add(node);
        }
        List<Long> unreachable = graph.nodes().stream().filter(n -> !levels.containsKey(n)).toList();

        return new BFSResult(start, List.copyOf(order), Collections.unmodifiableMap(levels),
                groups.stream().map(List::copyOf).toList(), List.copyOf(treeEdges),
                order.size(), graph.nodeCount(), unreachable);
    }
}
