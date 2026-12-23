package com.project.scanner.dto.dashboard;

import com.project.scanner.entity.Finding;

import java.math.BigDecimal;
import java.time.Instant;

public record FindingSummary(Long id, String title, String source, String severity, String status,
                             String assetIp, String cveId, BigDecimal cvssScore, BigDecimal riskScore,
                             String riskCategory, Instant createdAt) {

    public static FindingSummary from(Finding f) {
        return new FindingSummary(f.getId(), f.getTitle(), f.getSource().name(), f.getSeverity().name(),
                f.getStatus().name(), f.getAsset() == null ? null : f.getAsset().getIpAddress(),
                f.getCveId(), f.getCvssScore(), f.getRiskScore(),
                f.getRiskCategory() == null ? null : f.getRiskCategory().name(), f.getCreatedAt());
    }
}
