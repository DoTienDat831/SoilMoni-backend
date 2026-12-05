package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.entity.QualityCheck;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record QualityCheckResponse(
        UUID checkId,
        UUID siteId,
        Instant checkedAt,
        int totalReadings,
        int passedCount,
        int flaggedCount,
        int rejectedCount,
        int missingCount,
        int duplicateCount,
        int outlierCount,
        BigDecimal validPct,
        int activeRuleCount,
        String triggeredBy
) {
    public static QualityCheckResponse from(QualityCheck c) {
        return new QualityCheckResponse(
                c.getCheckId(),
                c.getSite().getSiteId(),
                c.getCheckedAt(),
                c.getTotalReadings(),
                c.getPassedCount(),
                c.getFlaggedCount(),
                c.getRejectedCount(),
                c.getMissingCount(),
                c.getDuplicateCount(),
                c.getOutlierCount(),
                c.getValidPct(),
                c.getActiveRuleCount(),
                c.getTriggeredBy()
        );
    }
}
