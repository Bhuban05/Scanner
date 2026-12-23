package com.example.Scanner.controller;

import com.example.Scanner.dto.algorithm.*;
import com.example.Scanner.security.UserPrincipal;
import com.example.Scanner.service.PriorityService;
import com.example.Scanner.service.RiskAnalysisService;
import com.example.Scanner.service.SimilarityService;
import com.example.Scanner.service.TopologyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Runs the five Java algorithms on real scan data. */
@RestController
@RequestMapping("/api/algorithms")
public class AlgorithmController {

    private final TopologyService topology;
    private final PriorityService priority;
    private final RiskAnalysisService risk;
    private final SimilarityService similarity;

    public AlgorithmController(TopologyService topology, PriorityService priority, RiskAnalysisService risk,
                               SimilarityService similarity) {
        this.topology = topology;
        this.priority = priority;
        this.risk = risk;
        this.similarity = similarity;
    }

    /** Algorithm 1. */
    @GetMapping("/scans/{scanId}/bfs")
    public BfsResponse bfs(@PathVariable long scanId, @RequestParam long start) {
        return topology.bfs(scanId, start);
    }

    /** Algorithm 2. */
    @GetMapping("/scans/{scanId}/dfs")
    public DfsResponse dfs(@PathVariable long scanId, @RequestParam long start) {
        return topology.dfs(scanId, start);
    }

    /** Algorithm 3. */
    @GetMapping("/scans/{scanId}/priority")
    public PriorityResponse priority(@PathVariable long scanId) {
        return priority.prioritise(scanId);
    }

    /** Algorithm 4: preview, nothing is saved. */
    @GetMapping("/scans/{scanId}/risk")
    public RiskScanResponse riskPreview(@PathVariable long scanId) {
        return risk.preview(scanId);
    }

    /** Algorithm 4: calculate and save the scores on the scan's findings. */
    @PostMapping("/scans/{scanId}/risk")
    public RiskScanResponse riskCalculate(@PathVariable long scanId) {
        return risk.calculateAndSave(scanId);
    }

    @GetMapping("/findings/{findingId}/risk")
    public RiskFindingResponse riskForFinding(@PathVariable long findingId) {
        return risk.explain(findingId);
    }

    /** Algorithm 5. */
    @GetMapping("/findings/similarity")
    public SimilarityResponse similarity(@RequestParam(required = false) Long scanId,
                                         @RequestParam(defaultValue = "0.5") double threshold) {
        return similarity.findSimilar(scanId, threshold);
    }

    @PutMapping("/findings/similarity/review")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reviewSimilarity(@AuthenticationPrincipal UserPrincipal me,
                                 @Valid @RequestBody SimilarityReviewRequest request) {
        similarity.review(request, me.id());
    }
}
