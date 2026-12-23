package com.example.Scanner.dto.algorithm;

import java.util.List;
import java.util.Map;

/** @param saved true if the scores were written to the findings, false for a preview */
public record RiskScanResponse(long scanId, Map<String, Double> weights, boolean saved,
                               List<RiskFindingResponse> findings, AlgorithmInfo algorithm) {
}
