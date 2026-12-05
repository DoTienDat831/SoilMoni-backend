package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.experiment.dto.*;
import com.example.soil_manager.model.experiment.service.ExperimentService;
import com.example.soil_manager.rest.ExperimentRest;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ExperimentRestImpl implements ExperimentRest {

    private final ExperimentService experimentService;

    public ExperimentRestImpl(ExperimentService experimentService) {
        this.experimentService = experimentService;
    }

    @Override
    public List<ExperimentDetailResponse> getExperiments(UUID siteId) {
        return experimentService.getExperiments(siteId);
    }

    @Override
    public ExperimentDetailResponse createExperiment(UUID siteId, ExperimentRequest request) {
        return experimentService.createExperiment(siteId, request);
    }

    @Override
    public ExperimentDetailResponse getExperiment(UUID experimentId) {
        return experimentService.getExperiment(experimentId);
    }

    @Override
    public ExperimentDetailResponse updateExperiment(UUID experimentId, ExperimentRequest request) {
        return experimentService.updateExperiment(experimentId, request);
    }

    @Override
    public void deleteExperiment(UUID experimentId) {
        experimentService.deleteExperiment(experimentId);
    }

    @Override
    public TreatmentResponse createTreatment(UUID experimentId, TreatmentRequest request) {
        return experimentService.createTreatment(experimentId, request);
    }

    @Override
    public TreatmentResponse updateTreatment(UUID treatmentId, TreatmentRequest request) {
        return experimentService.updateTreatment(treatmentId, request);
    }

    @Override
    public void deleteTreatment(UUID treatmentId) {
        experimentService.deleteTreatment(treatmentId);
    }

    @Override
    public TreatmentApplicationResponse assignApplication(
            UUID experimentId,
            AssignTreatmentApplicationRequest request
    ) {
        return experimentService.assignApplication(experimentId, request);
    }

    @Override
    public void removeApplication(UUID experimentId, UUID plotId) {
        experimentService.removeApplication(experimentId, plotId);
    }

    @Override
    public GrowthStageResponse createGrowthStage(UUID experimentId, GrowthStageRequest request) {
        return experimentService.createGrowthStage(experimentId, request);
    }

    @Override
    public GrowthStageResponse updateGrowthStage(UUID stageId, GrowthStageRequest request) {
        return experimentService.updateGrowthStage(stageId, request);
    }

    @Override
    public void deleteGrowthStage(UUID stageId) {
        experimentService.deleteGrowthStage(stageId);
    }
}
