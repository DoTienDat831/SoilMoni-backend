package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.enums.SafetyCheckStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateEnrichmentResultRequest(
        @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal ph,
        @DecimalMin("0.0") BigDecimal ec,
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal carbonPct,
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal moisturePct,
        SafetyCheckStatus pahStatus,
        SafetyCheckStatus heavyMetalsStatus,
        @Size(max = 150) String reviewedBy,
        @Size(max = 500) String notes
) {}
