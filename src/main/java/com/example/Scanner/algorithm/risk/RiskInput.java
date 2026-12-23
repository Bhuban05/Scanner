package com.example.Scanner.algorithm.risk;

/**
 * Normalised inputs, each on a 0-100 scale. A null value means "not available"
 * (for example, a finding with no CVSS score); it is never replaced with a guess.
 */
public record RiskInput(Double severity, Double cvss, Double confidence, Double exposure, Double assetImportance) {

    public RiskInput {
        check("severity", severity);
        check("cvss", cvss);
        check("confidence", confidence);
        check("exposure", exposure);
        check("assetImportance", assetImportance);
    }

    private static void check(String name, Double v) {
        if (v != null && (v < 0 || v > 100 || v.isNaN())) {
            throw new IllegalArgumentException(name + " must be between 0 and 100, was " + v);
        }
    }
}
