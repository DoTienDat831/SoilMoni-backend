package com.example.soil_manager.rest;

import com.example.soil_manager.model.experiment.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api")
public interface ExperimentRest {

    @GetMapping("/sites/{siteId}/experiments")
    List<ExperimentDetailResponse> getExperiments(@PathVariable UUID siteId);

    @PostMapping("/sites/{siteId}/experiments")
    @ResponseStatus(HttpStatus.CREATED)
    ExperimentDetailResponse createExperiment(
            @PathVariable UUID siteId,
            @Valid @RequestBody ExperimentRequest request
    );

    @GetMapping("/experiments/{experimentId}")
    ExperimentDetailResponse getExperiment(@PathVariable UUID experimentId);

    @PutMapping("/experiments/{experimentId}")
    ExperimentDetailResponse updateExperiment(
            @PathVariable UUID experimentId,
            @Valid @RequestBody ExperimentRequest request
    );

    @DeleteMapping("/experiments/{experimentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteExperiment(@PathVariable UUID experimentId);

    @PostMapping("/experiments/{experimentId}/treatments")
    @ResponseStatus(HttpStatus.CREATED)
    TreatmentResponse createTreatment(
            @PathVariable UUID experimentId,
            @Valid @RequestBody TreatmentRequest request
    );

    @PutMapping("/experiments/treatments/{treatmentId}")
    TreatmentResponse updateTreatment(
            @PathVariable UUID treatmentId,
            @Valid @RequestBody TreatmentRequest request
    );

    @DeleteMapping("/experiments/treatments/{treatmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteTreatment(@PathVariable UUID treatmentId);

    @PutMapping("/experiments/{experimentId}/applications")
    TreatmentApplicationResponse assignApplication(
            @PathVariable UUID experimentId,
            @Valid @RequestBody AssignTreatmentApplicationRequest request
    );

    @DeleteMapping("/experiments/{experimentId}/applications/{plotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeApplication(@PathVariable UUID experimentId, @PathVariable UUID plotId);

    @PostMapping("/experiments/{experimentId}/growth-stages")
    @ResponseStatus(HttpStatus.CREATED)
    GrowthStageResponse createGrowthStage(
            @PathVariable UUID experimentId,
            @Valid @RequestBody GrowthStageRequest request
    );

    @PutMapping("/experiments/growth-stages/{stageId}")
    GrowthStageResponse updateGrowthStage(
            @PathVariable UUID stageId,
            @Valid @RequestBody GrowthStageRequest request
    );

    @DeleteMapping("/experiments/growth-stages/{stageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteGrowthStage(@PathVariable UUID stageId);
}
