package com.example.Scanner.service;

import com.example.Scanner.dto.dashboard.CountItem;
import com.example.Scanner.entity.*;
import com.example.Scanner.entity.enums.*;
import com.example.Scanner.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Seeds a known data set and checks every dashboard figure is computed from it. */
@SpringBootTest
@ActiveProfiles("test")
class DashboardServiceIntegrationTest {

    @Autowired com.example.Scanner.repository.SimilarityReviewRepository reviews;
    @Autowired com.example.Scanner.repository.AssetLinkRepository links;
    @Autowired DashboardService dashboard;
    @Autowired TargetRepository targets;
    @Autowired ScanRepository scans;
    @Autowired AssetRepository assets;
    @Autowired PortRepository ports;
    @Autowired FindingRepository findings;

    @BeforeEach
    void seed() {
        reviews.deleteAll();
        links.deleteAll();
        findings.deleteAll();
        ports.deleteAll();
        assets.deleteAll();
        scans.deleteAll();
        targets.deleteAll();

        Target t = new Target();
        t.setName("Lab");
        t.setIpAddress("192.168.56.0/24");
        t.setTargetType(TargetType.NETWORK);
        targets.save(t);

        Scan s1 = scan(t, ScanStatus.COMPLETED);
        Scan s2 = scan(t, ScanStatus.RUNNING);

        Asset a1 = asset(s1, "192.168.56.10");
        Asset a2 = asset(s1, "192.168.56.11");
        Asset a1again = asset(s2, "192.168.56.10"); // same host seen by second scan

        port(a1, 22, "open");
        port(a1, 80, "open");
        port(a2, 443, "closed");
        port(a1again, 22, "open"); // duplicate host/port must be counted once

        finding(s1, a1, Severity.CRITICAL, FindingStatus.OPEN, new BigDecimal("92.50"), RiskCategory.CRITICAL);
        finding(s1, a1, Severity.HIGH, FindingStatus.OPEN, new BigDecimal("75.00"), RiskCategory.HIGH);
        finding(s1, a2, Severity.MEDIUM, FindingStatus.RESOLVED, null, null);
        finding(s1, a2, Severity.LOW, FindingStatus.FALSE_POSITIVE, null, null);
    }

    @Test
    void overviewCountsComeFromData() {
        var o = dashboard.overview();
        assertThat(o.totalScans()).isEqualTo(2);
        assertThat(o.completedScans()).isEqualTo(1);
        assertThat(o.runningScans()).isEqualTo(1);
        assertThat(o.totalAssets()).isEqualTo(2);
        assertThat(o.totalOpenPorts()).isEqualTo(2);
        assertThat(o.totalVulnerabilities()).isEqualTo(3); // false positive excluded
        assertThat(o.critical()).isEqualTo(1);
        assertThat(o.high()).isEqualTo(1);
        assertThat(o.medium()).isEqualTo(1);
        assertThat(o.low()).isZero();
    }

    @Test
    void distributionsAndRankings() {
        Map<String, Long> risk = dashboard.riskDistribution().stream()
                .collect(Collectors.toMap(CountItem::label, CountItem::count));
        assertThat(risk).containsEntry("CRITICAL", 1L).containsEntry("HIGH", 1L).containsEntry("NOT_SCORED", 1L);

        var top = dashboard.topVulnerableAssets(5);
        assertThat(top).hasSize(1);
        assertThat(top.get(0).ipAddress()).isEqualTo("192.168.56.10");
        assertThat(top.get(0).critical()).isEqualTo(1);

        var highest = dashboard.highestRiskFindings(5);
        assertThat(highest).extracting("riskScore")
                .containsExactly(new BigDecimal("92.50"), new BigDecimal("75.00"));

        var activity = dashboard.scanActivity(7);
        assertThat(activity).hasSize(7);
        assertThat(activity.get(6).total()).isEqualTo(2);
    }

    private Scan scan(Target t, ScanStatus status) {
        Scan s = new Scan();
        s.setTarget(t);
        s.setScanType(ScanType.NETWORK);
        s.setScanProfile("COMMON_PORTS");
        s.setStatus(status);
        return scans.save(s);
    }

    private Asset asset(Scan s, String ip) {
        Asset a = new Asset();
        a.setScan(s);
        a.setIpAddress(ip);
        a.setHostStatus("up");
        return assets.save(a);
    }

    private void port(Asset a, int n, String state) {
        Port p = new Port();
        p.setAsset(a);
        p.setPortNumber(n);
        p.setProtocol("tcp");
        p.setState(state);
        ports.save(p);
    }

    private void finding(Scan s, Asset a, Severity sev, FindingStatus st, BigDecimal risk, RiskCategory cat) {
        Finding f = new Finding();
        f.setScan(s);
        f.setAsset(a);
        f.setSource(FindingSource.MANUAL);
        f.setTitle("Test " + sev);
        f.setSeverity(sev);
        f.setStatus(st);
        f.setRiskScore(risk);
        f.setRiskCategory(cat);
        findings.save(f);
    }
}
