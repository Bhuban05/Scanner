package com.example.Scanner.algorithm.dfs;

import com.example.Scanner.algorithm.graph.Edge;
import com.example.Scanner.algorithm.graph.NetworkGraph;

import java.util.*;

/**
 * Algorithm 2: Depth-First Search over the network graph.
 *
 * <p><b>How it works:</b> start at one node and follow one path as deep as possible before
 * backtracking. This uses an explicit LIFO stack instead of recursion, so a long chain of
 * connected devices cannot overflow the Java call stack. Neighbours are pushed in reverse order,
 * so the visit order is the same as the classic recursive version (smallest neighbour first).
 *
 * <p>{@link #connectedComponents} runs DFS from every node not yet visited. Each run finds one
 * group of devices that are connected to each other but not to the rest of the network.
 *
 * <p><b>Time:</b> O(V + E). <b>Space:</b> O(V + E) in the worst case, because a node can be on the
 * stack once per incoming edge before it is marked visited.
 */
public final class DFSNetworkTraversal {

    private record Frame(long node, Long parent, int depth) {
    }

    public DFSResult traverse(NetworkGraph graph, long start) {
        if (!graph.hasNode(start)) {
            throw new IllegalArgumentException("Start node " + start + " is not in the graph");
        }
        Map<Long, Integer> depths = new LinkedHashMap<>();
        List<Long> order = new ArrayList<>();
        List<Edge> treeEdges = new ArrayList<>();
        int maxDepth = explore(graph, start, depths, order, treeEdges);
        return new DFSResult(start, List.copyOf(order), Collections.unmodifiableMap(depths),
                List.copyOf(treeEdges), maxDepth, order.size(), graph.nodeCount());
    }

    /** Groups of mutually reachable nodes, each sorted, ordered by their smallest node id. */
    public List<List<Long>> connectedComponents(NetworkGraph graph) {
        Map<Long, Integer> visited = new HashMap<>();
        List<List<Long>> components = new ArrayList<>();
        for (long node : graph.nodes()) {
            if (!visited.containsKey(node)) {
                List<Long> component = new ArrayList<>();
                explore(graph, node, visited, component, new ArrayList<>());
                Collections.sort(component);
                components.add(List.copyOf(component));
            }
        }
        return List.copyOf(components);
    }

    /** Iterative DFS from {@code start}; fills the collections and returns the maximum depth. */
    private int explore(NetworkGraph graph, long start, Map<Long, Integer> depths, List<Long> order,
                        List<Edge> treeEdges) {
        Deque<Frame> stack = new ArrayDeque<>();
        stack.push(new Frame(start, null, 0));
        int maxDepth = 0;
        while (!stack.isEmpty()) {
            Frame f = stack.pop();
            if (depths.containsKey(f.node())) {
                continue;
            }
            depths.put(f.node(), f.depth());
            order.add(f.node());
            maxDepth = Math.max(maxDepth, f.depth());
            if (f.parent() != null) {
                treeEdges.add(new Edge(f.parent(), f.node()));
            }
            List<Long> neighbours = new ArrayList<>(graph.neighbours(f.node()));
            Collections.reverse(neighbours); // smallest id is pushed last, so it is popped first
            for (long next : neighbours) {
                if (!depths.containsKey(next)) {
                    stack.push(new Frame(next, f.node(), f.depth() + 1));
                }
            }
        }
        return maxDepth;
    }
}
