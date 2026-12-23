package com.example.Scanner.dto.algorithm;

import java.util.List;
import java.util.Map;

public record BfsResponse(long scanId, NodeView startNode, List<Long> order, List<List<Long>> levels,
                          Map<Long, Integer> levelOf, List<EdgeView> treeEdges, int visitedCount, int totalNodes,
                          List<Long> unreachable, GraphResponse graph, AlgorithmInfo algorithm) {
}
