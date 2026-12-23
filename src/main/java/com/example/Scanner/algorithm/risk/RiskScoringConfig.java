package com.example.Scanner.algorithm.risk;

/**
 * Weights of the five risk factors. They must be non-negative and add up to 1.0 (100%).
 * The application reads them from application.properties (app.risk.weights.*).
 */
public record RiskScoringConfig(double severity, double cvss, double confidence, double exposure,
                                double assetImportance) {

    private static final double TOLERANCE = 1e-6;

    public RiskScoringConfig {
        double[] all = {severity, cvss, confidence, exposure, assetImportance};
        for (double w : all) {
            if (w < 0 || Double.isNaN(w)) {
                throw new IllegalArgumentException("Risk weights must be non-negative numbers");
            }
        }
        double sum = severity + cvss + confidence + exposure + assetImportance;
        if (Math.abs(sum - 1.0) > TOLERANCE) {
            throw new IllegalArgumentException("Risk weights must add up to 1.0 but add up to " + sum);
        }
    }

    /** The weights from the project specification: 30 / 30 / 15 / 15 / 10 %. */
    public static RiskScoringConfig defaults() {
        return new RiskScoringConfig(0.30, 0.30, 0.15, 0.15, 0.10);
    }
}
