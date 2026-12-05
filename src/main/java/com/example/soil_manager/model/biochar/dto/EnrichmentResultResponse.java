package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.entity.EnrichmentResult;
import com.example.soil_manager.model.biochar.enums.SafetyCheckStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EnrichmentResultResponse(
        UUID resultId,
        UUID enrichmentId,
        Instant testedAt,
        BigDecimal ph,
        BigDecimal ec,
        BigDecimal carbonPct,
        BigDecimal moisturePct,
        SafetyCheckStatus pahStatus,
        SafetyCheckStatus heavyMetalsStatus,
        boolean passed,
        String reviewedBy,
        String notes
) {
    public static EnrichmentResultResponse from(EnrichmentResult result) {
        return new EnrichmentResultResponse(
                result.getResultId(),
                result.getEnrichmentBatch().getEnrichmentId(),
                result.getTestedAt(),
                result.getPh(),
                result.getEc(),
                result.getCarbonPct(),
                result.getMoisturePct(),
                result.getPahStatus(),
                result.getHeavyMetalsStatus(),
                result.isPassed(),
                result.getReviewedBy(),
                result.getNotes()
        );
    }
}
