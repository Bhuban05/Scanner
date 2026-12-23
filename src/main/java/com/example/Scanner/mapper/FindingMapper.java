package com.example.Scanner.mapper;

import com.example.Scanner.dto.dashboard.FindingSummary;
import com.example.Scanner.entity.Finding;
import org.springframework.stereotype.Component;

@Component
public class FindingMapper {

    public FindingSummary toSummary(Finding f) {
        return new FindingSummary(
                f.getId(),
                f.getTitle(),
                f.getSource().name(),
                f.getSeverity().name(),
                f.getStatus().name(),
                f.getAsset() == null ? null : f.getAsset().getIpAddress(),
                f.getCveId(),
                f.getCvssScore(),
                f.getRiskScore(),
                f.getRiskCategory() == null ? null : f.getRiskCategory().name(),
                f.getCreatedAt());
    }
}
