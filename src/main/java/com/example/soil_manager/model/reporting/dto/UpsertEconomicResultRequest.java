package com.example.soil_manager.model.reporting.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record UpsertEconomicResultRequest(
        UUID treatmentId,
        @DecimalMin("0.0") BigDecimal cropYieldTHa,
        @DecimalMin("0.0") BigDecimal inputCostPerHa,
        @DecimalMin("0.0") BigDecimal biocharCostPerTon,
        @DecimalMin("0.0") BigDecimal revenuePerHa,
        @Size(max = 10) String currency,
        @Size(max = 500) String notes
) {}
