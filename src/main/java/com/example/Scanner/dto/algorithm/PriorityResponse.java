package com.example.Scanner.dto.algorithm;

import com.example.Scanner.algorithm.heap.HeapStep;

import java.math.BigDecimal;
import java.util.List;

public record PriorityResponse(long scanId, List<PriorityRow> ranking, List<HeapNode> heapArray,
                               List<HeapStep> buildSteps, AlgorithmInfo algorithm) {

    /**
     * @param scoreSource STORED if the saved risk score was used, CALCULATED if it was computed
     *                    now because the finding had not been scored yet
     */
    public record PriorityRow(int rank, long findingId, String title, String assetIp, String severity,
                              double riskScore, String riskCategory, String cveId, BigDecimal cvssScore,
                              String status, String scoreSource) {
    }

    /** One position of the heap array: children of index i are 2i+1 and 2i+2. */
    public record HeapNode(int index, long findingId, double riskScore) {
    }
}
