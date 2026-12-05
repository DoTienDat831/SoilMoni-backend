package com.example.soil_manager.model.experiment.dto;

import com.example.soil_manager.model.experiment.enums.ExperimentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ExperimentRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 100) String cropSeason,
        @Size(max = 150) String cropName,
        LocalDate startDate,
        LocalDate endDate,
        ExperimentStatus status,
        @Size(max = 1000) String notes
) {}
