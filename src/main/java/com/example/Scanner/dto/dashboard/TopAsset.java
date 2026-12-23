package com.example.Scanner.dto.dashboard;

import java.math.BigDecimal;

public record TopAsset(String ipAddress, String hostname, long findings, long critical, long high,
                       BigDecimal maxRiskScore) {
}
