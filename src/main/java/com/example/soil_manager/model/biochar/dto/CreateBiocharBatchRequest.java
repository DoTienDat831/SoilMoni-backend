package com.example.soil_manager.model.biochar.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateBiocharBatchRequest(
        @NotNull UUID feedstockId,
        @NotNull @DecimalMin("0.01") BigDecimal inputKg,
        @NotNull @Min(200) @Max(1000) Integer pyrolysisTempC,
        @NotNull @Min(1) Integer pyrolysisDurationMin,
        LocalDate productionDate
) {}
