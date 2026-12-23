package com.example.Scanner.algorithm.risk;

import com.example.Scanner.entity.enums.RiskCategory;

import java.util.List;

/**
 * Full explanation of one risk calculation, so an analyst can check every step.
 *
 * @param factors  each factor's input, configured weight, effective weight and contribution
 * @param score    final weighted risk score, 0-100, rounded to 2 decimals
 * @param category CRITICAL (90-100), HIGH (70-89), MEDIUM (40-69), LOW (above 0, below 40), INFORMATIONAL (0)
 * @param formula  the calculation written out with the actual numbers
 * @param notes    plain-language remarks, e.g. a missing input whose weight was redistributed
 */
public record RiskCalculationResult(List<FactorContribution> factors, double score, RiskCategory category,
                                    String formula, List<String> notes) {

    /**
     * @param name              factor name
     * @param input             normalised input 0-100, or null if unavailable
     * @param configuredWeight  weight from the configuration
     * @param effectiveWeight   weight actually used, after redistributing unavailable factors
     * @param contribution      input × effective weight
     */
    public record FactorContribution(String name, Double input, double configuredWeight, double effectiveWeight,
                                     double contribution) {

        public boolean available() {
            return input != null;
        }
    }
}
