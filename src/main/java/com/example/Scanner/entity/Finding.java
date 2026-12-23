package com.example.Scanner.entity;

import com.example.Scanner.entity.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Normalised security finding. Columns are split into two groups:
 * scanner evidence (what a tool actually reported) and calculated values
 * (produced by the Weighted Risk Scoring algorithm). The two are never mixed.
 */
@Entity
@Table(name = "findings")
@Getter
@Setter
@NoArgsConstructor
public class Finding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id")
    private Scan scan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id")
    private Asset asset;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "port_id")
    private Port port;

    // ---- scanner evidence ----
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FindingSource source;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Confidence confidence = Confidence.MEDIUM;

    @Column(columnDefinition = "TEXT")
    private String evidence;

    @Column(name = "cve_id", length = 30)
    private String cveId;

    @Column(name = "cwe_id", length = 20)
    private String cweId;

    @Column(name = "cvss_score", precision = 3, scale = 1)
    private BigDecimal cvssScore;

    @Column(name = "affected_url", length = 2000)
    private String affectedUrl;

    @Column(name = "affected_port")
    private Integer affectedPort;

    @Column(length = 255)
    private String parameter;

    @Column(columnDefinition = "TEXT")
    private String remediation;

    @Column(name = "reference_links", columnDefinition = "TEXT")
    private String referenceLinks;

    // ---- calculated values (Weighted Risk Scoring) ----
    @Column(name = "severity_input", precision = 5, scale = 2)
    private BigDecimal severityInput;

    @Column(name = "confidence_input", precision = 5, scale = 2)
    private BigDecimal confidenceInput;

    @Column(name = "exposure_input", precision = 5, scale = 2)
    private BigDecimal exposureInput;

    @Column(name = "asset_importance_input", precision = 5, scale = 2)
    private BigDecimal assetImportanceInput;

    @Column(name = "cvss_input", precision = 5, scale = 2)
    private BigDecimal cvssInput;

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_category", length = 20)
    private RiskCategory riskCategory;

    // ---- workflow ----
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FindingStatus status = FindingStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
