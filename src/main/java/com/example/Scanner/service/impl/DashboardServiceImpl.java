package com.example.Scanner.service.impl;

import com.example.Scanner.dto.dashboard.*;
import com.example.Scanner.entity.Scan;
import com.example.Scanner.entity.enums.FindingStatus;
import com.example.Scanner.entity.enums.RiskCategory;
import com.example.Scanner.entity.enums.ScanStatus;
import com.example.Scanner.entity.enums.Severity;
import com.example.Scanner.mapper.FindingMapper;
import com.example.Scanner.repository.*;
import com.example.Scanner.service.DashboardService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

/** All dashboard figures are computed from database records; nothing is hard-coded. */
@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    /** Statuses that still need analyst attention. */
    static final List<FindingStatus> ACTIVE = List.of(FindingStatus.OPEN, FindingStatus.IN_PROGRESS);

    private final ScanRepository scans;
    private final AssetRepository assets;
    private final PortRepository ports;
    private final FindingRepository findings;
    private final FindingMapper findingMapper;

    public DashboardServiceImpl(ScanRepository scans, AssetRepository assets, PortRepository ports,
                                FindingRepository findings, FindingMapper findingMapper) {
        this.scans = scans;
        this.assets = assets;
        this.ports = ports;
        this.findings = findings;
        this.findingMapper = findingMapper;
    }

    @Override
    public DashboardOverview overview() {
        Map<String, Long> sev = severityMap();
        return new DashboardOverview(
                scans.count(),
                scans.countByStatus(ScanStatus.COMPLETED),
                scans.countByStatus(ScanStatus.RUNNING),
                assets.countDistinctIpAddresses(),
                ports.countDistinctOpenPorts(),
                findings.countByStatusNot(FindingStatus.FALSE_POSITIVE),
                sev.get("CRITICAL"), sev.get("HIGH"), sev.get("MEDIUM"), sev.get("LOW"), sev.get("INFO"));
    }

    /** Counts per severity, false positives excluded. Every severity is present, zero if none. */
    @Override
    public List<CountItem> severityDistribution() {
        return severityMap().entrySet().stream().map(e -> new CountItem(e.getKey(), e.getValue())).toList();
    }

    /** Counts per calculated risk category; findings not yet scored are reported as NOT_SCORED. */
    @Override
    public List<CountItem> riskDistribution() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (RiskCategory c : RiskCategory.values()) {
            map.put(c.name(), 0L);
        }
        map.put("NOT_SCORED", 0L);
        for (Object[] row : findings.countByRiskCategory(FindingStatus.FALSE_POSITIVE)) {
            String key = row[0] == null ? "NOT_SCORED" : ((RiskCategory) row[0]).name();
            map.put(key, (Long) row[1]);
        }
        return map.entrySet().stream().map(e -> new CountItem(e.getKey(), e.getValue())).toList();
    }

    /** Scans created per UTC day over the last {@code days} days, including days with none. */
    @Override
    public List<ScanActivityPoint> scanActivity(int days) {
        int span = Math.max(1, Math.min(days, 90));
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate first = today.minusDays(span - 1L);
        Instant since = first.atStartOfDay(ZoneOffset.UTC).toInstant();

        Map<LocalDate, long[]> buckets = new TreeMap<>();
        for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) {
            buckets.put(d, new long[3]);
        }
        for (Scan s : scans.findByCreatedAtGreaterThanEqual(since)) {
            long[] b = buckets.get(LocalDate.ofInstant(s.getCreatedAt(), ZoneOffset.UTC));
            if (b == null) {
                continue;
            }
            b[0]++;
            if (s.getStatus() == ScanStatus.COMPLETED) b[1]++;
            if (s.getStatus() == ScanStatus.FAILED) b[2]++;
        }
        return buckets.entrySet().stream()
                .map(e -> new ScanActivityPoint(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
                .toList();
    }

    @Override
    public List<TopAsset> topVulnerableAssets(int limit) {
        return findings.topVulnerableAssets(ACTIVE, PageRequest.of(0, clamp(limit))).stream()
                .map(r -> new TopAsset((String) r[0], (String) r[1], (Long) r[2], toLong(r[3]), toLong(r[4]),
                        (BigDecimal) r[5]))
                .toList();
    }

    @Override
    public List<FindingSummary> recentFindings(int limit) {
        return findings.findAllByOrderByCreatedAtDesc(PageRequest.of(0, clamp(limit))).stream()
                .map(findingMapper::toSummary).toList();
    }

    /**
     * Active findings with the highest stored risk score. This is a database ordering for the
     * dashboard widget; the Max Heap prioritisation algorithm is exposed separately (Phase 7).
     */
    @Override
    public List<FindingSummary> highestRiskFindings(int limit) {
        return findings.findByRiskScoreNotNullAndStatusInOrderByRiskScoreDesc(ACTIVE, PageRequest.of(0, clamp(limit)))
                .stream().map(findingMapper::toSummary).toList();
    }

    private Map<String, Long> severityMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (Severity s : Severity.values()) {
            map.put(s.name(), 0L);
        }
        for (Object[] row : findings.countBySeverity(FindingStatus.FALSE_POSITIVE)) {
            map.put(((Severity) row[0]).name(), (Long) row[1]);
        }
        return map;
    }

    private static int clamp(int limit) {
        return Math.max(1, Math.min(limit, 50));
    }

    private static long toLong(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
