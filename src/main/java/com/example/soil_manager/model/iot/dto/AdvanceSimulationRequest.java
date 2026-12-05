package com.example.soil_manager.model.iot.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record AdvanceSimulationRequest(
        @Min(1) @Max(720) int hours,
        @Min(1) @Max(24) Integer stepHours
) {}
