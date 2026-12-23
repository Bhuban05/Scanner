package com.example.Scanner.service;

import com.example.Scanner.dto.algorithm.RiskFindingResponse;
import com.example.Scanner.dto.algorithm.RiskScanResponse;

/** Weighted risk scoring for real findings. */
public interface RiskAnalysisService {

    /** Calculates scores for every finding of a scan without saving them. */
    RiskScanResponse preview(long scanId);

    /** Calculates scores and saves the inputs, score and category on each finding. */
    RiskScanResponse calculateAndSave(long scanId);

    RiskFindingResponse explain(long findingId);
}
