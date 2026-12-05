package com.example.soil_manager.model.experiment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record GrowthStageRequest(
        @NotBlank @Size(max = 100) String stageName,
        @Min(1) int stageOrder,
        @NotNull LocalDate startedAt,
        LocalDate endedAt,
        @Size(max = 500) String notes
) {}
