package com.example.soil_manager.model.experiment.dto;

import com.example.soil_manager.model.experiment.enums.AmendmentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TreatmentRequest(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        boolean control,
        AmendmentType amendmentType,
        @DecimalMin("0.0") BigDecimal biocharDoseValue,
        @Size(max = 30) String biocharDoseUnit,
        @Size(max = 500) String formulaNotes
) {}
