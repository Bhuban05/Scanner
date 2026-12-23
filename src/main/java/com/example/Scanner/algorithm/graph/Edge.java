package com.example.Scanner.algorithm.graph;

/** An undirected connection between two nodes, stored with the smaller id first. */
public record Edge(long from, long to) {

    public static Edge of(long a, long b) {
        return a <= b ? new Edge(a, b) : new Edge(b, a);
    }
}
