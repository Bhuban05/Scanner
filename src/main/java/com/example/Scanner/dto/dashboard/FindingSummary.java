package com.example.Scanner.dto.dashboard;

import java.math.BigDecimal;
import java.time.Instant;

public record FindingSummary(Long id, String title, String source, String severity, String status,
                             String assetIp, String cveId, BigDecimal cvssScore, BigDecimal riskScore,
                             String riskCategory, Instant createdAt) {
}
