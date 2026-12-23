package com.example.Scanner.dto.algorithm;

import java.util.List;
import java.util.Map;

public record DfsResponse(long scanId, NodeView startNode, List<Long> order, Map<Long, Integer> depths,
                          List<EdgeView> treeEdges, int maxDepth, int visitedCount, int totalNodes,
                          List<List<Long>> connectedComponents, GraphResponse graph, AlgorithmInfo algorithm) {
}
