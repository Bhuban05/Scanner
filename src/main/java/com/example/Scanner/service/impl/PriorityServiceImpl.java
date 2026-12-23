package com.example.Scanner.service.impl;

import com.example.Scanner.algorithm.heap.HeapStep;
import com.example.Scanner.algorithm.heap.PriorityItem;
import com.example.Scanner.algorithm.heap.VulnerabilityPriorityQueue;
import com.example.Scanner.algorithm.heap.VulnerabilityPriorityResult;
import com.example.Scanner.algorithm.risk.RiskCalculationResult;
import com.example.Scanner.algorithm.risk.RiskScoringService;
import com.example.Scanner.dto.algorithm.AlgorithmInfo;
import com.example.Scanner.dto.algorithm.PriorityResponse;
import com.example.Scanner.entity.Finding;
import com.example.Scanner.entity.enums.FindingStatus;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.mapper.RiskInputMapper;
import com.example.Scanner.repository.FindingRepository;
import com.example.Scanner.repository.ScanRepository;
import com.example.Scanner.service.PriorityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.IntStream;

/**
 * Ranks a scan's open findings with the Max Heap. A finding that already has a saved risk score
 * uses it; one that has not been scored yet is scored now (and marked CALCULATED), so nothing is
 * left out and no value is invented.
 */
@Service
public class PriorityServiceImpl implements PriorityService {

    private static final List<FindingStatus> ACTIVE = List.of(FindingStatus.OPEN, FindingStatus.IN_PROGRESS);
    private static final int MAX_STEPS_RETURNED = 1_000;

    private final ScanRepository scans;
    private final FindingRepository findings;
    private final RiskScoringService scoring;
    private final RiskInputMapper inputMapper;

    public PriorityServiceImpl(ScanRepository scans, FindingRepository findings, RiskScoringService scoring,
                               RiskInputMapper inputMapper) {
        this.scans = scans;
        this.findings = findings;
        this.scoring = scoring;
        this.inputMapper = inputMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PriorityResponse prioritise(long scanId) {
        if (!scans.existsById(scanId)) {
            throw ResourceNotFoundException.of("Scan " + scanId);
        }
        Map<Long, Finding> byId = new HashMap<>();
        Map<Long, String> sources = new HashMap<>();
        Map<Long, String> categories = new HashMap<>();
        List<PriorityItem> items = new ArrayList<>();
        for (Finding f : findings.findByScanIdAndStatusInOrderByIdAsc(scanId, ACTIVE)) {
            double score;
            if (f.getRiskScore() != null) {
                score = f.getRiskScore().doubleValue();
                sources.put(f.getId(), "STORED");
                categories.put(f.getId(), f.getRiskCategory() == null ? null : f.getRiskCategory().name());
            } else {
                RiskCalculationResult r = scoring.calculate(inputMapper.toInput(f));
                score = r.score();
                sources.put(f.getId(), "CALCULATED");
                categories.put(f.getId(), r.category().name());
            }
            byId.put(f.getId(), f);
            items.add(new PriorityItem(f.getId(), score, RiskInputMapper.severityRank(f.getSeverity())));
        }

        VulnerabilityPriorityResult result = VulnerabilityPriorityQueue.rankAll(items);
        List<PriorityResponse.PriorityRow> rows = result.ranking().stream().map(r -> {
            Finding f = byId.get(r.item().findingId());
            return new PriorityResponse.PriorityRow(r.rank(), f.getId(), f.getTitle(),
                    f.getAsset() == null ? null : f.getAsset().getIpAddress(), f.getSeverity().name(),
                    r.item().riskScore(), categories.get(f.getId()), f.getCveId(), f.getCvssScore(),
                    f.getStatus().name(), sources.get(f.getId()));
        }).toList();
        List<PriorityResponse.HeapNode> heapArray = IntStream.range(0, result.heapArray().size())
                .mapToObj(i -> new PriorityResponse.HeapNode(i, result.heapArray().get(i).findingId(),
                        result.heapArray().get(i).riskScore()))
                .toList();
        List<HeapStep> steps = result.buildSteps().size() > MAX_STEPS_RETURNED
                ? result.buildSteps().subList(0, MAX_STEPS_RETURNED) : result.buildSteps();
        return new PriorityResponse(scanId, rows, heapArray, steps, AlgorithmInfo.MAX_HEAP);
    }
}
