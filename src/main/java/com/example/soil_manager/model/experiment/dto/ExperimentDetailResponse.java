package com.example.soil_manager.model.experiment.dto;

import com.example.soil_manager.model.experiment.entity.Experiment;
import com.example.soil_manager.model.experiment.enums.ExperimentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ExperimentDetailResponse(
        UUID experimentId,
        UUID siteId,
        String name,
        String cropSeason,
        String cropName,
        LocalDate startDate,
        LocalDate endDate,
        ExperimentStatus status,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        List<TreatmentResponse> treatments,
        List<TreatmentApplicationResponse> applications,
        List<GrowthStageResponse> growthStages
) {
    public static ExperimentDetailResponse from(
            Experiment experiment,
            List<TreatmentResponse> treatments,
            List<TreatmentApplicationResponse> applications,
            List<GrowthStageResponse> growthStages
    ) {
        return new ExperimentDetailResponse(
                experiment.getExperimentId(),
                experiment.getSite().getSiteId(),
                experiment.getName(),
                experiment.getCropSeason(),
                experiment.getCropName(),
                experiment.getStartDate(),
                experiment.getEndDate(),
                experiment.getStatus(),
                experiment.getNotes(),
                experiment.getCreatedAt(),
                experiment.getUpdatedAt(),
                treatments,
                applications,
                growthStages
        );
    }
}
