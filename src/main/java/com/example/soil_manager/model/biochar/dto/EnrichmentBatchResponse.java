package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.entity.EnrichmentBatch;
import com.example.soil_manager.model.biochar.enums.EnrichmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EnrichmentBatchResponse(
        UUID enrichmentId,
        UUID siteId,
        UUID biocharId,
        String biocharCode,
        String feedstockType,
        String batchCode,
        BigDecimal biocharUsedKg,
        String enrichmentMethod,
        String additiveDetails,
        Integer durationHours,
        Instant startedAt,
        Instant completedAt,
        EnrichmentStatus status,
        EnrichmentResultResponse latestResult,
        Instant createdAt,
        Instant updatedAt
) {
    public static EnrichmentBatchResponse from(EnrichmentBatch batch, EnrichmentResultResponse latestResult) {
        return new EnrichmentBatchResponse(
                batch.getEnrichmentId(),
                batch.getSite().getSiteId(),
                batch.getBiocharBatch().getBiocharId(),
                batch.getBiocharBatch().getBatchCode(),
                batch.getBiocharBatch().getFeedstock().getFeedstockType(),
                batch.getBatchCode(),
                batch.getBiocharUsedKg(),
                batch.getEnrichmentMethod(),
                batch.getAdditiveDetails(),
                batch.getDurationHours(),
                batch.getStartedAt(),
                batch.getCompletedAt(),
                batch.getStatus(),
                latestResult,
                batch.getCreatedAt(),
                batch.getUpdatedAt()
        );
    }
}
