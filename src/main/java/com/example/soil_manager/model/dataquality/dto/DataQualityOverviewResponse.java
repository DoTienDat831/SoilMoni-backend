package com.example.soil_manager.model.dataquality.dto;

import java.util.List;

public record DataQualityOverviewResponse(
        QualityCheckResponse latestCheck,
        long openIssueCount,
        int activeRuleCount,
        int totalRuleCount,
        List<QualityCheckResponse> trend
) {}
