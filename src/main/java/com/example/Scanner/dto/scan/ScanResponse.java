package com.example.Scanner.dto.scan;

import com.example.Scanner.dto.dashboard.FindingSummary;

import java.time.Instant;
import java.util.List;

/**
 * One scan as the frontend sees it. List views carry only the counts;
 * {@code GET /api/scans/{id}} also fills assets, ports and findings.
 */
public record ScanResponse(
        long id,
        String target,
        String targetType,
        String scanType,
        String status,
        String scanProfile,
        String errorMessage,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt,
        int portCount,
        int findingCount,
        List<AssetView> assets,
        List<PortView> ports,
        List<FindingSummary> findings) {

    public record AssetView(long id, String ipAddress, String hostname, String hostStatus) {
    }

    public record PortView(int portNumber, String protocol, String state, String serviceName,
                           String product, String version) {
    }
}
