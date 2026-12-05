package com.example.soil_manager.model.experiment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AssignTreatmentApplicationRequest(
        @NotNull UUID plotId,
        @NotNull UUID treatmentId,
        UUID enrichmentBatchId,
        LocalDate appliedAt,
        @DecimalMin("0.0") BigDecimal actualDoseValue,
        @Size(max = 30) String doseUnit,
        @Size(max = 500) String notes
) {}
