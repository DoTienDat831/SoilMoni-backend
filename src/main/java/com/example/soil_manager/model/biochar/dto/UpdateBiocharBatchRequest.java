package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.enums.PyrolysisStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateBiocharBatchRequest(
        @DecimalMin("0.0") BigDecimal outputKg,
        @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal rawPh,
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal rawCarbonPct,
        PyrolysisStatus status
) {}
