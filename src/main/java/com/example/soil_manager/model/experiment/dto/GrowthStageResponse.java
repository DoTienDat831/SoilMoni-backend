package com.example.soil_manager.model.experiment.dto;

import com.example.soil_manager.model.experiment.entity.GrowthStage;

import java.time.LocalDate;
import java.util.UUID;

public record GrowthStageResponse(
        UUID stageId,
        UUID experimentId,
        String stageName,
        int stageOrder,
        LocalDate startedAt,
        LocalDate endedAt,
        String notes
) {
    public static GrowthStageResponse from(GrowthStage stage) {
        return new GrowthStageResponse(
                stage.getStageId(),
                stage.getExperiment().getExperimentId(),
                stage.getStageName(),
                stage.getStageOrder(),
                stage.getStartedAt(),
                stage.getEndedAt(),
                stage.getNotes()
        );
    }
}
