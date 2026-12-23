package com.example.Scanner.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Weighted risk scoring weights (prefix app.risk.weights). They must add up to 1.0;
 * the application refuses to start otherwise. Defaults follow the project specification.
 */
@ConfigurationProperties(prefix = "app.risk.weights")
public record RiskWeightsProperties(Double severity, Double cvss, Double confidence, Double exposure,
                                    Double assetImportance) {

    public RiskWeightsProperties {
        severity = severity == null ? 0.30 : severity;
        cvss = cvss == null ? 0.30 : cvss;
        confidence = confidence == null ? 0.15 : confidence;
        exposure = exposure == null ? 0.15 : exposure;
        assetImportance = assetImportance == null ? 0.10 : assetImportance;
    }
}
