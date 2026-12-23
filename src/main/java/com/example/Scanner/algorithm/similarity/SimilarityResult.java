package com.example.Scanner.algorithm.similarity;

import java.util.List;

/**
 * @param documentCount  number of findings compared
 * @param vocabularySize distinct terms across all findings
 * @param threshold      minimum similarity (0-1) for a pair to be reported
 * @param pairs          pairs at or above the threshold, most similar first
 * @param groups         clusters of findings linked by such pairs (possible duplicates), each of size 2 or more
 */
public record SimilarityResult(int documentCount, int vocabularySize, double threshold,
                               List<SimilarPair> pairs, List<List<Long>> groups) {

    /**
     * @param similarity    cosine similarity, 0-1
     * @param matchingTerms shared terms, ordered by how much they contribute to the similarity
     */
    public record SimilarPair(long findingA, long findingB, double similarity, List<String> matchingTerms) {
    }
}
