package com.example.soil_manager.model.reporting.dto;

import com.example.soil_manager.model.reporting.entity.EconomicResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EconomicResultResponse(
        UUID resultId,
        UUID experimentId,
        UUID treatmentId,
        String treatmentCode,
        String treatmentName,
        BigDecimal cropYieldTHa,
        BigDecimal inputCostPerHa,
        BigDecimal biocharCostPerTon,
        BigDecimal revenuePerHa,
        BigDecimal netReturnPerHa,
        String currency,
        String notes,
        Instant updatedAt
) {
    public static EconomicResultResponse from(EconomicResult r) {
        return new EconomicResultResponse(
                r.getResultId(),
                r.getExperiment().getExperimentId(),
                r.getTreatment() == null ? null : r.getTreatment().getTreatmentId(),
                r.getTreatment() == null ? null : r.getTreatment().getCode(),
                r.getTreatment() == null ? "Whole experiment" : r.getTreatment().getName(),
                r.getCropYieldTHa(),
                r.getInputCostPerHa(),
                r.getBiocharCostPerTon(),
                r.getRevenuePerHa(),
                r.getNetReturnPerHa(),
                r.getCurrency(),
                r.getNotes(),
                r.getUpdatedAt()
        );
    }
}
