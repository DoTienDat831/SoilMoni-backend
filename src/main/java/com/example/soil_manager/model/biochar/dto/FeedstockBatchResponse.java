package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.entity.FeedstockBatch;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record FeedstockBatchResponse(
        UUID feedstockId,
        UUID siteId,
        String batchCode,
        String feedstockType,
        String sourceLocation,
        BigDecimal collectedKg,
        BigDecimal remainingKg,
        BigDecimal moisturePct,
        LocalDate collectedDate,
        String notes,
        Instant createdAt
) {
    public static FeedstockBatchResponse from(FeedstockBatch batch) {
        return new FeedstockBatchResponse(
                batch.getFeedstockId(),
                batch.getSite().getSiteId(),
                batch.getBatchCode(),
                batch.getFeedstockType(),
                batch.getSourceLocation(),
                batch.getCollectedKg(),
                batch.getRemainingKg(),
                batch.getMoisturePct(),
                batch.getCollectedDate(),
                batch.getNotes(),
                batch.getCreatedAt()
        );
    }
}
