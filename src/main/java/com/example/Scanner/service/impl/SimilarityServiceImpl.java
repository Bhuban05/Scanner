package com.example.Scanner.service.impl;

import com.example.Scanner.algorithm.similarity.FindingSimilarityService;
import com.example.Scanner.algorithm.similarity.FindingSimilarityService.SimilarityDocument;
import com.example.Scanner.algorithm.similarity.SimilarityResult;
import com.example.Scanner.dto.algorithm.AlgorithmInfo;
import com.example.Scanner.dto.algorithm.SimilarityResponse;
import com.example.Scanner.dto.algorithm.SimilarityReviewRequest;
import com.example.Scanner.entity.Finding;
import com.example.Scanner.entity.SimilarityReview;
import com.example.Scanner.entity.enums.FindingStatus;
import com.example.Scanner.exception.BadRequestException;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.repository.FindingRepository;
import com.example.Scanner.repository.ScanRepository;
import com.example.Scanner.repository.SimilarityReviewRepository;
import com.example.Scanner.repository.UserRepository;
import com.example.Scanner.service.SimilarityService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Suggests possible duplicates among open findings. Suggestions are only stored as analyst
 * reviews; no finding is ever merged or deleted because of similarity.
 */
@Service
public class SimilarityServiceImpl implements SimilarityService {

    private static final List<FindingStatus> ACTIVE = List.of(FindingStatus.OPEN, FindingStatus.IN_PROGRESS);
    /** Pairwise comparison is O(n²), so a run across all scans is limited to this many findings. */
    static final int MAX_FINDINGS = 1_000;

    private final ScanRepository scans;
    private final FindingRepository findings;
    private final SimilarityReviewRepository reviews;
    private final UserRepository users;
    private final FindingSimilarityService similarity;

    public SimilarityServiceImpl(ScanRepository scans, FindingRepository findings, SimilarityReviewRepository reviews,
                                 UserRepository users, FindingSimilarityService similarity) {
        this.scans = scans;
        this.findings = findings;
        this.reviews = reviews;
        this.users = users;
        this.similarity = similarity;
    }

    @Override
    @Transactional(readOnly = true)
    public SimilarityResponse findSimilar(Long scanId, double threshold) {
        if (threshold < 0 || threshold > 1) {
            throw new BadRequestException("threshold must be between 0 and 1");
        }
        List<Finding> list;
        if (scanId != null) {
            if (!scans.existsById(scanId)) {
                throw ResourceNotFoundException.of("Scan " + scanId);
            }
            list = findings.findByScanIdAndStatusInOrderByIdAsc(scanId, ACTIVE);
        } else {
            list = findings.findByStatusInOrderByIdAsc(ACTIVE, PageRequest.of(0, MAX_FINDINGS));
        }
        Map<Long, Finding> byId = list.stream()
                .collect(Collectors.toMap(Finding::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        List<SimilarityDocument> docs = list.stream()
                .map(f -> new SimilarityDocument(f.getId(), f.getTitle() + " " + Objects.toString(f.getDescription(), "")))
                .toList();
        SimilarityResult result = similarity.analyse(docs, threshold);

        Map<String, String> decisions = reviews.findByFindingLowIdIn(byId.keySet()).stream()
                .collect(Collectors.toMap(r -> key(r.getFindingLowId(), r.getFindingHighId()),
                        r -> r.getStatus().name(), (a, b) -> a));

        List<SimilarityResponse.PairView> pairs = result.pairs().stream()
                .map(p -> new SimilarityResponse.PairView(ref(byId.get(p.findingA())), ref(byId.get(p.findingB())),
                        p.similarity(), Math.round(p.similarity() * 10_000) / 100.0, p.matchingTerms(),
                        decisions.getOrDefault(key(p.findingA(), p.findingB()), "PENDING")))
                .toList();
        return new SimilarityResponse(scanId, threshold, result.documentCount(), result.vocabularySize(), pairs,
                result.groups(), AlgorithmInfo.SIMILARITY);
    }

    @Override
    @Transactional
    public void review(SimilarityReviewRequest req, Long userId) {
        if (req.findingAId().equals(req.findingBId())) {
            throw new BadRequestException("A finding cannot be compared with itself");
        }
        long low = Math.min(req.findingAId(), req.findingBId());
        long high = Math.max(req.findingAId(), req.findingBId());
        if (!findings.existsById(low) || !findings.existsById(high)) {
            throw ResourceNotFoundException.of("Finding");
        }
        SimilarityReview review = reviews.findByFindingLowIdAndFindingHighId(low, high).orElseGet(() -> {
            var r = new SimilarityReview();
            r.setFindingLowId(low);
            r.setFindingHighId(high);
            return r;
        });
        review.setStatus(req.status());
        review.setNote(req.note() == null || req.note().isBlank() ? null : req.note().trim());
        review.setReviewedBy(userId == null ? null : users.getReferenceById(userId));
        reviews.save(review);
    }

    private static SimilarityResponse.FindingRef ref(Finding f) {
        return new SimilarityResponse.FindingRef(f.getId(), f.getTitle(), f.getSeverity().name(), f.getSource().name(),
                f.getAsset() == null ? null : f.getAsset().getIpAddress());
    }

    private static String key(long a, long b) {
        return Math.min(a, b) + ":" + Math.max(a, b);
    }
}
