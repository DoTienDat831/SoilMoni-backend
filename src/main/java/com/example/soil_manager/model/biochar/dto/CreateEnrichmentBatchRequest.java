package com.example.soil_manager.model.biochar.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateEnrichmentBatchRequest(
        @NotNull UUID biocharId,
        @NotNull @DecimalMin("0.01") BigDecimal biocharUsedKg,
        @NotBlank @Size(max = 150) String enrichmentMethod,
        @Size(max = 300) String additiveDetails,
        @NotNull @Min(1) Integer durationHours
) {}
