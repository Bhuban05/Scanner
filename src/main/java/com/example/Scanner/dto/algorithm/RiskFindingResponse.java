package com.example.Scanner.dto.algorithm;

import com.example.Scanner.algorithm.risk.RiskCalculationResult;

import java.math.BigDecimal;

/**
 * One finding's risk calculation next to the original scanner evidence. The CVSS score shown is
 * the scanner/NVD value (0-10); it is one input, not the calculated risk score.
 */
public record RiskFindingResponse(long findingId, String title, String assetIp, String severity, String confidence,
                                  BigDecimal originalCvssScore, RiskCalculationResult calculation) {
}
