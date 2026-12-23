package com.example.Scanner.mapper;

import com.example.Scanner.algorithm.risk.ExposureRule;
import com.example.Scanner.algorithm.risk.RiskInput;
import com.example.Scanner.entity.Finding;
import com.example.Scanner.entity.enums.Confidence;
import com.example.Scanner.entity.enums.Severity;
import org.springframework.stereotype.Component;

/**
 * Converts a finding's scanner evidence into the normalised 0-100 inputs of the risk formula.
 * Every mapping is a fixed, documented rule; a value the scanner did not provide stays null.
 */
@Component
public class RiskInputMapper {

    /** CRITICAL 100, HIGH 80, MEDIUM 50, LOW 20, INFO 0. */
    public static double severity(Severity s) {
        return switch (s) {
            case CRITICAL -> 100;
            case HIGH -> 80;
            case MEDIUM -> 50;
            case LOW -> 20;
            case INFO -> 0;
        };
    }

    /** CONFIRMED 100, HIGH 80, MEDIUM 60, LOW 30, FALSE_POSITIVE 0. */
    public static double confidence(Confidence c) {
        return switch (c) {
            case CONFIRMED -> 100;
            case HIGH -> 80;
            case MEDIUM -> 60;
            case LOW -> 30;
            case FALSE_POSITIVE -> 0;
        };
    }

    /** Severity as a number for tie-breaking in the priority queue: CRITICAL 4 ... INFO 0. */
    public static int severityRank(Severity s) {
        return switch (s) {
            case CRITICAL -> 4;
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
            case INFO -> 0;
        };
    }

    public RiskInput toInput(Finding f) {
        Double cvss = f.getCvssScore() == null ? null : f.getCvssScore().doubleValue() * 10;  // 0-10 → 0-100
        Double exposure = f.getAsset() == null ? null : ExposureRule.score(f.getAsset().getIpAddress());
        Double importance = f.getAsset() == null ? null : (double) f.getAsset().getImportance();
        return new RiskInput(severity(f.getSeverity()), cvss, confidence(f.getConfidence()), exposure, importance);
    }
}
