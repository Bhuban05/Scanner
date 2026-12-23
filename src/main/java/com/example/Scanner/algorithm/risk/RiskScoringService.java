package com.example.Scanner.algorithm.risk;

import com.example.Scanner.entity.enums.RiskCategory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Algorithm 4: Weighted Risk Scoring.
 *
 * <pre>
 * Risk = Severity×w1 + CVSS×w2 + Confidence×w3 + Exposure×w4 + AssetImportance×w5
 * </pre>
 * Every input is normalised to 0-100 and the weights add up to 1, so the score is also 0-100.
 *
 * <p><b>Missing inputs:</b> if an input is unavailable (most often CVSS, which only CVE-matched
 * findings have), its weight is shared among the available factors in proportion to their own
 * weights: effectiveWeight = weight / (sum of available weights). The note in the result says so.
 * If nothing is available, the score is 0 (INFORMATIONAL).
 *
 * <p>The CVSS score (a 0-10 vendor rating) is one input; it is not the same as this risk score.
 *
 * <p><b>Time and space:</b> O(1) per finding (a fixed five factors); O(n) for n findings.
 */
public final class RiskScoringService {

    private final RiskScoringConfig config;

    public RiskScoringService(RiskScoringConfig config) {
        this.config = config;
    }

    public RiskScoringConfig config() {
        return config;
    }

    public RiskCalculationResult calculate(RiskInput in) {
        String[] names = {"Severity", "CVSS", "Confidence", "Exposure", "Asset importance"};
        Double[] inputs = {in.severity(), in.cvss(), in.confidence(), in.exposure(), in.assetImportance()};
        double[] weights = {config.severity(), config.cvss(), config.confidence(), config.exposure(),
                config.assetImportance()};

        double availableWeight = 0;
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i] != null) {
                availableWeight += weights[i];
            }
        }

        List<RiskCalculationResult.FactorContribution> factors = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        List<String> terms = new ArrayList<>();
        double total = 0;
        for (int i = 0; i < inputs.length; i++) {
            double effective = inputs[i] == null || availableWeight == 0 ? 0 : weights[i] / availableWeight;
            double contribution = inputs[i] == null ? 0 : inputs[i] * effective;
            total += contribution;
            factors.add(new RiskCalculationResult.FactorContribution(names[i], inputs[i], weights[i], effective,
                    round(contribution)));
            if (inputs[i] == null) {
                if (weights[i] > 0) {
                    notes.add(names[i] + " is not available; its " + percent(weights[i])
                            + " weight was shared among the other factors.");
                }
            } else {
                terms.add(String.format(Locale.ROOT, "%.2f×%.4f", inputs[i], effective));
            }
        }

        double score = availableWeight == 0 ? 0 : round(total);
        if (availableWeight == 0) {
            notes.add("No inputs are available, so the score is 0.");
        }
        RiskCategory category = categorise(score);
        String formula = (terms.isEmpty() ? "0" : String.join(" + ", terms))
                + String.format(Locale.ROOT, " = %.2f → %s", score, category);
        return new RiskCalculationResult(List.copyOf(factors), score, category, formula, List.copyOf(notes));
    }

    /** CRITICAL 90-100, HIGH 70-89.99, MEDIUM 40-69.99, LOW above 0 and below 40, INFORMATIONAL exactly 0. */
    public static RiskCategory categorise(double score) {
        if (score >= 90) return RiskCategory.CRITICAL;
        if (score >= 70) return RiskCategory.HIGH;
        if (score >= 40) return RiskCategory.MEDIUM;
        if (score > 0) return RiskCategory.LOW;
        return RiskCategory.INFORMATIONAL;
    }

    private static double round(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static String percent(double w) {
        return String.format(Locale.ROOT, "%.0f%%", w * 100);
    }
}
