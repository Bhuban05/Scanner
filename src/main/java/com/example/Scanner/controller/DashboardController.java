package com.example.Scanner.controller;

import com.example.Scanner.dto.dashboard.*;
import com.example.Scanner.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/overview")
    public DashboardOverview overview() {
        return dashboard.overview();
    }

    @GetMapping("/severity")
    public List<CountItem> severity() {
        return dashboard.severityDistribution();
    }

    @GetMapping("/risk-distribution")
    public List<CountItem> riskDistribution() {
        return dashboard.riskDistribution();
    }

    @GetMapping("/scan-activity")
    public List<ScanActivityPoint> scanActivity(@RequestParam(defaultValue = "14") int days) {
        return dashboard.scanActivity(days);
    }

    @GetMapping("/top-assets")
    public List<TopAsset> topAssets(@RequestParam(defaultValue = "5") int limit) {
        return dashboard.topVulnerableAssets(limit);
    }

    @GetMapping("/recent-findings")
    public List<FindingSummary> recentFindings(@RequestParam(defaultValue = "8") int limit) {
        return dashboard.recentFindings(limit);
    }

    @GetMapping("/highest-risk")
    public List<FindingSummary> highestRisk(@RequestParam(defaultValue = "8") int limit) {
        return dashboard.highestRiskFindings(limit);
    }
}
