package com.example.Scanner.dto.algorithm;

/** Name, complexity and a one-line explanation, shown next to every algorithm result. */
public record AlgorithmInfo(String name, String timeComplexity, String spaceComplexity, String explanation) {

    public static final AlgorithmInfo BFS = new AlgorithmInfo("Breadth-First Search", "O(V + E)", "O(V)",
            "Visits the network level by level from the start asset using a FIFO queue; "
                    + "each asset's level is its shortest hop count from the start.");
    public static final AlgorithmInfo DFS = new AlgorithmInfo("Depth-First Search", "O(V + E)", "O(V + E)",
            "Follows one path as deep as possible before backtracking, using a LIFO stack; "
                    + "repeated from every unvisited asset it finds the connected components.");
    public static final AlgorithmInfo MAX_HEAP = new AlgorithmInfo("Max Heap priority queue",
            "Build O(n), each extraction O(log n), full ranking O(n log n)", "O(n)",
            "Keeps the highest risk score at the root; extracting the root repeatedly gives the remediation order.");
    public static final AlgorithmInfo RISK = new AlgorithmInfo("Weighted Risk Scoring", "O(1) per finding", "O(1)",
            "Risk = Severity×w1 + CVSS×w2 + Confidence×w3 + Exposure×w4 + AssetImportance×w5, all inputs 0-100.");
    public static final AlgorithmInfo SIMILARITY = new AlgorithmInfo("TF-IDF + Cosine Similarity",
            "O(T) vectorising + O(n² × k) comparing", "O(T + pairs)",
            "Weights each term by how specific it is, then compares findings by the angle between their vectors.");
}
