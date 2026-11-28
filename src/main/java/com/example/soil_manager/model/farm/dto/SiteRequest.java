package com.example.soil_manager.model.farm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.util.List;

public record SiteRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 500) String address,
        @DecimalMin(value = "0.01") BigDecimal areaM2,
        @Min(0) Integer plantCount,
        @Size(max = 50) String status,
        @NotNull @Size(min = 1, max = 20) List<@Valid PlotRequest> plots
) {
}
