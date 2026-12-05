package com.example.soil_manager.model.iot.dto;

import jakarta.validation.constraints.NotBlank;

public record SimulationActionRequest(
        @NotBlank String action
) {}
