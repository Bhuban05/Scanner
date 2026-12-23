package com.example.Scanner.service;

import com.example.Scanner.dto.algorithm.SimilarityResponse;
import com.example.Scanner.dto.algorithm.SimilarityReviewRequest;

/** Possible duplicate findings, found with TF-IDF and cosine similarity, and analyst review of them. */
public interface SimilarityService {

    /** @param scanId limit the comparison to one scan, or null for all open findings */
    SimilarityResponse findSimilar(Long scanId, double threshold);

    void review(SimilarityReviewRequest request, Long userId);
}
