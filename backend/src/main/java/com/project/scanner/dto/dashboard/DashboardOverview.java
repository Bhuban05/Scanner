package com.project.scanner.dto.dashboard;

public record DashboardOverview(long totalScans, long completedScans, long runningScans,
                                long totalAssets, long totalOpenPorts, long totalVulnerabilities,
                                long critical, long high, long medium, long low, long info) {
}
