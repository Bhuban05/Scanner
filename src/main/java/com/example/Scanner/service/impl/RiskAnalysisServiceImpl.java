package com.example.Scanner.service.impl;

import com.example.Scanner.algorithm.risk.RiskCalculationResult;
import com.example.Scanner.algorithm.risk.RiskInput;
import com.example.Scanner.algorithm.risk.RiskScoringConfig;
import com.example.Scanner.algorithm.risk.RiskScoringService;
import com.example.Scanner.dto.algorithm.AlgorithmInfo;
import com.example.Scanner.dto.algorithm.RiskFindingResponse;
import com.example.Scanner.dto.algorithm.RiskScanResponse;
import com.example.Scanner.entity.Finding;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.mapper.RiskInputMapper;
import com.example.Scanner.repository.FindingRepository;
import com.example.Scanner.repository.ScanRepository;
import com.example.Scanner.service.RiskAnalysisService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RiskAnalysisServiceImpl implements RiskAnalysisService {

    private final ScanRepository scans;
    private final FindingRepository findings;
    private final RiskScoringService scoring;
    private final RiskInputMapper inputMapper;

    public RiskAnalysisServiceImpl(ScanRepository scans, FindingRepository findings, RiskScoringService scoring,
                                   RiskInputMapper inputMapper) {
        this.scans = scans;
        this.findings = findings;
        this.scoring = scoring;
        this.inputMapper = inputMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public RiskScanResponse preview(long scanId) {
        return new RiskScanResponse(scanId, weights(), false,
                scanFindings(scanId).stream().map(this::explain).toList(), AlgorithmInfo.RISK);
    }

    @Override
    @Transactional
    public RiskScanResponse calculateAndSave(long scanId) {
        List<RiskFindingResponse> results = scanFindings(scanId).stream().map(f -> {
            RiskInput in = inputMapper.toInput(f);
            RiskCalculationResult r = scoring.calculate(in);
            // Calculated values go to their own columns; scanner evidence (severity, CVSS...) is untouched.
            f.setSeverityInput(dec(in.severity()));
            f.setCvssInput(dec(in.cvss()));
            f.setConfidenceInput(dec(in.confidence()));
            f.setExposureInput(dec(in.exposure()));
            f.setAssetImportanceInput(dec(in.assetImportance()));
            f.setRiskScore(dec(r.score()));
            f.setRiskCategory(r.category());
            return toResponse(f, r);
        }).toList();
        return new RiskScanResponse(scanId, weights(), true, results, AlgorithmInfo.RISK);
    }

    @Override
    @Transactional(readOnly = true)
    public RiskFindingResponse explain(long findingId) {
        Finding f = findings.findById(findingId).orElseThrow(() -> ResourceNotFoundException.of("Finding"));
        return explain(f);
    }

    private RiskFindingResponse explain(Finding f) {
        return toResponse(f, scoring.calculate(inputMapper.toInput(f)));
    }

    private List<Finding> scanFindings(long scanId) {
        if (!scans.existsById(scanId)) {
            throw ResourceNotFoundException.of("Scan " + scanId);
        }
        return findings.findByScanIdOrderByIdAsc(scanId);
    }

    private static RiskFindingResponse toResponse(Finding f, RiskCalculationResult r) {
        return new RiskFindingResponse(f.getId(), f.getTitle(),
                f.getAsset() == null ? null : f.getAsset().getIpAddress(),
                f.getSeverity().name(), f.getConfidence().name(), f.getCvssScore(), r);
    }

    private Map<String, Double> weights() {
        RiskScoringConfig c = scoring.config();
        Map<String, Double> w = new LinkedHashMap<>();
        w.put("severity", c.severity());
        w.put("cvss", c.cvss());
        w.put("confidence", c.confidence());
        w.put("exposure", c.exposure());
        w.put("assetImportance", c.assetImportance());
        return w;
    }

    private static BigDecimal dec(Double v) {
        return v == null ? null : BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
