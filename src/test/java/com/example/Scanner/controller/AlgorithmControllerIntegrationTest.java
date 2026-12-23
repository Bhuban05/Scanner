package com.example.Scanner.controller;

import com.example.Scanner.entity.*;
import com.example.Scanner.entity.enums.*;
import com.example.Scanner.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs every algorithm endpoint on a seeded scan:
 * <pre>
 *  a1 (203.0.113.10, public) ─ a2 (192.168.56.11) ─ a3 (192.168.56.12)      a4 (192.168.56.13, no links)
 * </pre>
 * Expected values are calculated by hand in the comments.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AlgorithmControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired RefreshTokenRepository tokens;
    @Autowired AuditLogRepository audit;
    @Autowired TargetRepository targets;
    @Autowired ScanRepository scans;
    @Autowired AssetRepository assets;
    @Autowired AssetLinkRepository links;
    @Autowired FindingRepository findings;
    @Autowired SimilarityReviewRepository reviews;

    String token;
    long scanId, a1, a2, a3, a4, f1, f2, f3, f4, f5;

    @BeforeEach
    void seed() throws Exception {
        reviews.deleteAll();
        links.deleteAll();
        findings.deleteAll();
        assets.deleteAll();
        scans.deleteAll();
        targets.deleteAll();
        audit.deleteAll();
        tokens.deleteAll();
        users.deleteAll();

        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "analyst", "email", "analyst@example.test",
                                "password", "Passw0rdA"))))
                .andReturn().getResponse().getContentAsString();
        token = mapper.readTree(body).get("accessToken").asText();

        Target t = new Target();
        t.setName("Lab");
        t.setIpAddress("192.168.56.0/24");
        t.setTargetType(TargetType.NETWORK);
        targets.save(t);
        Scan s = new Scan();
        s.setTarget(t);
        s.setScanType(ScanType.FULL);
        s.setScanProfile("COMPREHENSIVE");
        s.setStatus(ScanStatus.COMPLETED);
        scanId = scans.save(s).getId();

        Asset x1 = asset(s, "203.0.113.10"), x2 = asset(s, "192.168.56.11"),
                x3 = asset(s, "192.168.56.12"), x4 = asset(s, "192.168.56.13");
        a1 = x1.getId(); a2 = x2.getId(); a3 = x3.getId(); a4 = x4.getId();
        link(x1, x2);
        link(x2, x3);

        // 100×.30 + 98×.30 + 100×.15 + 100×.15 + 50×.10 = 94.40 → CRITICAL
        f1 = finding(s, x1, "SQL injection in login form", Severity.CRITICAL, "9.8", Confidence.CONFIRMED, FindingStatus.OPEN);
        // no CVSS: (50×.30 + 60×.15 + 60×.15 + 50×.10) / .70 = 38 / .70 = 54.29 → MEDIUM
        f2 = finding(s, x2, "Missing HTTP security headers", Severity.MEDIUM, null, Confidence.MEDIUM, FindingStatus.OPEN);
        f3 = finding(s, x3, "HTTP response does not include security headers", Severity.MEDIUM, null, Confidence.MEDIUM, FindingStatus.OPEN);
        f4 = finding(s, x3, "Old banner disclosure", Severity.LOW, null, Confidence.LOW, FindingStatus.RESOLVED);
        // 80×.30 + 75×.30 + 80×.15 + 60×.15 + 50×.10 = 72.50 → HIGH
        f5 = finding(s, x4, "Outdated OpenSSH version", Severity.HIGH, "7.5", Confidence.HIGH, FindingStatus.OPEN);
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder b) {
        return b.header("Authorization", "Bearer " + token);
    }

    @Test
    void bfsAndDfsRunOnTheScanGraph() throws Exception {
        mvc.perform(auth(get("/api/algorithms/scans/{id}/bfs", scanId).param("start", String.valueOf(a1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order", contains((int) a1, (int) a2, (int) a3)))
                .andExpect(jsonPath("$.visitedCount").value(3))
                .andExpect(jsonPath("$.totalNodes").value(4))
                .andExpect(jsonPath("$.unreachable", contains((int) a4)))
                .andExpect(jsonPath("$.algorithm.timeComplexity").value("O(V + E)"));

        mvc.perform(auth(get("/api/algorithms/scans/{id}/dfs", scanId).param("start", String.valueOf(a2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order", contains((int) a2, (int) a1, (int) a3)))
                .andExpect(jsonPath("$.connectedComponents.length()").value(2))
                .andExpect(jsonPath("$.connectedComponents[1]", contains((int) a4)));
    }

    @Test
    void analystLinkExtendsTheGraph() throws Exception {
        String created = mvc.perform(auth(post("/api/topology/scans/{id}/links", scanId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("assetAId", a4, "assetBId", a3, "note", "same switch"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("MODELLED"))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(auth(get("/api/algorithms/scans/{id}/bfs", scanId).param("start", String.valueOf(a1))))
                .andExpect(jsonPath("$.levelOf." + a4).value(3))
                .andExpect(jsonPath("$.unreachable.length()").value(0));

        long linkId = mapper.readTree(created).get("linkId").asLong();
        mvc.perform(auth(delete("/api/topology/links/{id}", linkId))).andExpect(status().isNoContent());
        mvc.perform(auth(post("/api/topology/scans/{id}/links", scanId)).contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("assetAId", a1, "assetBId", a1))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void riskPreviewDoesNotSaveButCalculateDoes() throws Exception {
        mvc.perform(auth(get("/api/algorithms/scans/{id}/risk", scanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.weights.cvss").value(0.30))
                .andExpect(jsonPath("$.findings[0].calculation.score").value(94.4))
                .andExpect(jsonPath("$.findings[0].originalCvssScore").value(9.8));
        assertThat(findings.findById(f1).orElseThrow().getRiskScore()).isNull();

        mvc.perform(auth(post("/api/algorithms/scans/{id}/risk", scanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));
        Finding saved = findings.findById(f1).orElseThrow();
        assertThat(saved.getRiskScore()).isEqualByComparingTo("94.40");
        assertThat(saved.getRiskCategory()).isEqualTo(RiskCategory.CRITICAL);
        assertThat(saved.getCvssScore()).isEqualByComparingTo("9.8");        // scanner evidence unchanged
        assertThat(saved.getExposureInput()).isEqualByComparingTo("100.00");
        assertThat(findings.findById(f2).orElseThrow().getRiskScore()).isEqualByComparingTo("54.29");
        assertThat(findings.findById(f2).orElseThrow().getCvssInput()).isNull();

        mvc.perform(auth(get("/api/algorithms/findings/{id}/risk", f2)))
                .andExpect(jsonPath("$.calculation.notes[0]").value(org.hamcrest.Matchers.containsString("CVSS is not available")));
    }

    @Test
    void priorityQueueRanksOpenFindingsByRisk() throws Exception {
        // 94.40 (f1) > 72.50 (f5) > 54.29 (f2) = 54.29 (f3, same severity, newer); f4 is resolved.
        mvc.perform(auth(get("/api/algorithms/scans/{id}/priority", scanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ranking[*].findingId", contains((int) f1, (int) f5, (int) f2, (int) f3)))
                .andExpect(jsonPath("$.ranking[0].riskScore", closeTo(94.4, 0.001)))
                .andExpect(jsonPath("$.ranking[0].scoreSource").value("CALCULATED"))
                .andExpect(jsonPath("$.heapArray[0].findingId").value((int) f1))
                .andExpect(jsonPath("$.heapArray.length()").value(4));
    }

    @Test
    void similarityFindsDuplicateAndRecordsReview() throws Exception {
        mvc.perform(auth(get("/api/algorithms/findings/similarity").param("scanId", String.valueOf(scanId))
                        .param("threshold", "0.3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentCount").value(4))
                .andExpect(jsonPath("$.pairs.length()").value(1))
                .andExpect(jsonPath("$.pairs[0].findingA.id").value((int) f2))
                .andExpect(jsonPath("$.pairs[0].findingB.id").value((int) f3))
                .andExpect(jsonPath("$.pairs[0].reviewStatus").value("PENDING"))
                .andExpect(jsonPath("$.groups[0]", contains((int) f2, (int) f3)));

        mvc.perform(auth(put("/api/algorithms/findings/similarity/review")).contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("findingAId", f3, "findingBId", f2,
                                "status", "CONFIRMED_DUPLICATE"))))
                .andExpect(status().isNoContent());

        mvc.perform(auth(get("/api/algorithms/findings/similarity").param("scanId", String.valueOf(scanId))
                        .param("threshold", "0.3")))
                .andExpect(jsonPath("$.pairs[0].reviewStatus").value("CONFIRMED_DUPLICATE"));
        assertThat(findings.count()).isEqualTo(5);  // nothing deleted
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        mvc.perform(auth(get("/api/algorithms/scans/{id}/bfs", 999_999).param("start", "1")))
                .andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/algorithms/scans/{id}/bfs", scanId).param("start", "999999")))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/algorithms/findings/similarity").param("threshold", "1.5")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/algorithms/scans/{id}/priority", scanId)).andExpect(status().isUnauthorized());
    }

    private Asset asset(Scan s, String ip) {
        Asset a = new Asset();
        a.setScan(s);
        a.setIpAddress(ip);
        a.setHostStatus("up");
        return assets.save(a);
    }

    private void link(Asset x, Asset y) {
        AssetLink l = new AssetLink();
        l.setAssetA(x);
        l.setAssetB(y);
        l.setSource(LinkSource.MODELLED);
        links.save(l);
    }

    private long finding(Scan s, Asset a, String title, Severity sev, String cvss, Confidence conf, FindingStatus st) {
        Finding f = new Finding();
        f.setScan(s);
        f.setAsset(a);
        f.setSource(FindingSource.MANUAL);
        f.setTitle(title);
        f.setSeverity(sev);
        f.setCvssScore(cvss == null ? null : new BigDecimal(cvss));
        f.setConfidence(conf);
        f.setStatus(st);
        return findings.save(f).getId();
    }
}
