package com.example.soil_manager.model.experiment.dto;

import com.example.soil_manager.model.experiment.entity.TreatmentApplication;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TreatmentApplicationResponse(
        UUID applicationId,
        UUID experimentId,
        UUID treatmentId,
        String treatmentCode,
        String treatmentName,
        UUID plotId,
        String plotName,
        UUID enrichmentBatchId,
        String enrichmentBatchCode,
        LocalDate appliedAt,
        BigDecimal actualDoseValue,
        String doseUnit,
        String notes
) {
    public static TreatmentApplicationResponse from(TreatmentApplication app) {
        return new TreatmentApplicationResponse(
                app.getApplicationId(),
                app.getExperiment().getExperimentId(),
                app.getTreatment().getTreatmentId(),
                app.getTreatment().getCode(),
                app.getTreatment().getName(),
                app.getPlot().getPlotId(),
                app.getPlot().getName(),
                app.getEnrichmentBatch() == null ? null : app.getEnrichmentBatch().getEnrichmentId(),
                app.getEnrichmentBatch() == null ? null : app.getEnrichmentBatch().getBatchCode(),
                app.getAppliedAt(),
                app.getActualDoseValue(),
                app.getDoseUnit(),
                app.getNotes()
        );
    }
}
