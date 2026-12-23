package com.example.Scanner.algorithm.graph;

import java.util.*;

/**
 * Undirected graph stored as an adjacency list.
 *
 * <p>Nodes are ids (asset ids for the network, finding ids for similarity groups). Neighbours are
 * kept sorted, so BFS and DFS always visit them in ascending id order and every run gives the
 * same, reproducible result.
 *
 * <p>Space: O(V + E).
 */
public final class NetworkGraph {

    private final Map<Long, SortedSet<Long>> adjacency = new TreeMap<>();

    /** Adds a node with no connections. O(log V). */
    public NetworkGraph addNode(long id) {
        adjacency.computeIfAbsent(id, k -> new TreeSet<>());
        return this;
    }

    /** Adds an undirected edge, creating missing nodes. Self-loops are ignored. O(log V + log deg). */
    public NetworkGraph addEdge(long a, long b) {
        addNode(a);
        addNode(b);
        if (a != b) {
            adjacency.get(a).add(b);
            adjacency.get(b).add(a);
        }
        return this;
    }

    public boolean hasNode(long id) {
        return adjacency.containsKey(id);
    }

    /** All nodes in ascending order. */
    public Set<Long> nodes() {
        return Collections.unmodifiableSet(adjacency.keySet());
    }

    /** Neighbours of a node in ascending order. */
    public SortedSet<Long> neighbours(long id) {
        SortedSet<Long> n = adjacency.get(id);
        if (n == null) {
            throw new IllegalArgumentException("Node " + id + " is not in the graph");
        }
        return Collections.unmodifiableSortedSet(n);
    }

    public int nodeCount() {
        return adjacency.size();
    }

    public int edgeCount() {
        return edges().size();
    }

    /** Every edge once, smaller id first. */
    public List<Edge> edges() {
        List<Edge> list = new ArrayList<>();
        adjacency.forEach((a, ns) -> ns.stream().filter(b -> a < b).forEach(b -> list.add(new Edge(a, b))));
        return list;
    }
}
