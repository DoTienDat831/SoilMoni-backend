package com.example.soil_manager.model.farm.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record PlotRequest(
        UUID plotId,
        @NotBlank @Size(max = 150) String name,
        @DecimalMin(value = "0.01") BigDecimal areaM2,
        @NotNull @Min(0) @Max(19) Integer rowIndex,
        @NotNull @Min(0) @Max(19) Integer columnIndex,
        @Size(max = 150) String cropName,
        @Size(max = 100) String soilType,
        @Size(max = 50) String status
) {}
