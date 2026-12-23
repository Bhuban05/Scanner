package com.example.Scanner.dto.algorithm;

import java.util.List;

public record SimilarityResponse(Long scanId, double threshold, int documentCount, int vocabularySize,
                                 List<PairView> pairs, List<List<Long>> groups, AlgorithmInfo algorithm) {

    public record FindingRef(long id, String title, String severity, String source, String assetIp) {
    }

    /**
     * @param reviewStatus PENDING until an analyst decides, then CONFIRMED_DUPLICATE or NOT_DUPLICATE
     */
    public record PairView(FindingRef findingA, FindingRef findingB, double similarity, double similarityPercent,
                           List<String> matchingTerms, String reviewStatus) {
    }
}
