package com.example.Scanner.service;

import com.example.Scanner.dto.dashboard.*;

import java.util.List;

/** Dashboard figures, all computed from database records. */
public interface DashboardService {

    DashboardOverview overview();

    List<CountItem> severityDistribution();

    List<CountItem> riskDistribution();

    List<ScanActivityPoint> scanActivity(int days);

    List<TopAsset> topVulnerableAssets(int limit);

    List<FindingSummary> recentFindings(int limit);

    List<FindingSummary> highestRiskFindings(int limit);
}
