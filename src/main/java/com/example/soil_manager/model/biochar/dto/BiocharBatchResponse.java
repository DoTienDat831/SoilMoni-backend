package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.entity.BiocharBatch;
import com.example.soil_manager.model.biochar.enums.PyrolysisStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BiocharBatchResponse(
        UUID biocharId,
        UUID siteId,
        UUID feedstockId,
        String feedstockCode,
        String feedstockType,
        String batchCode,
        BigDecimal inputKg,
        BigDecimal outputKg,
        BigDecimal yieldPct,
        Integer pyrolysisTempC,
        Integer pyrolysisDurationMin,
        LocalDate productionDate,
        BigDecimal rawPh,
        BigDecimal rawCarbonPct,
        PyrolysisStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static BiocharBatchResponse from(BiocharBatch batch) {
        return new BiocharBatchResponse(
                batch.getBiocharId(),
                batch.getSite().getSiteId(),
                batch.getFeedstock().getFeedstockId(),
                batch.getFeedstock().getBatchCode(),
                batch.getFeedstock().getFeedstockType(),
                batch.getBatchCode(),
                batch.getInputKg(),
                batch.getOutputKg(),
                batch.getYieldPct(),
                batch.getPyrolysisTempC(),
                batch.getPyrolysisDurationMin(),
                batch.getProductionDate(),
                batch.getRawPh(),
                batch.getRawCarbonPct(),
                batch.getStatus(),
                batch.getCreatedAt(),
                batch.getUpdatedAt()
        );
    }
}
