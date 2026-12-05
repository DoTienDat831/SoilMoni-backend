package com.example.soil_manager.model.biochar.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateFeedstockBatchRequest(
        @NotBlank @Size(max = 150) String feedstockType,
        @Size(max = 200) String sourceLocation,
        @NotNull @DecimalMin("0.01") BigDecimal collectedKg,
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal moisturePct,
        LocalDate collectedDate,
        @Size(max = 500) String notes
) {}
