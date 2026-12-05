package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.biochar.dto.*;
import com.example.soil_manager.model.biochar.enums.EnrichmentStatus;
import com.example.soil_manager.model.biochar.enums.PyrolysisStatus;
import com.example.soil_manager.model.biochar.service.BiocharWorkflowService;
import com.example.soil_manager.rest.BiocharRest;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class BiocharRestImpl implements BiocharRest {

    private final BiocharWorkflowService workflowService;

    public BiocharRestImpl(BiocharWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public List<FeedstockBatchResponse> getFeedstockBatches(UUID siteId) {
        return workflowService.getFeedstockBatches(siteId);
    }

    @Override
    public FeedstockBatchResponse createFeedstockBatch(UUID siteId, CreateFeedstockBatchRequest request) {
        return workflowService.createFeedstockBatch(siteId, request);
    }

    @Override
    public void deleteFeedstockBatch(UUID feedstockId) {
        workflowService.deleteFeedstockBatch(feedstockId);
    }

    @Override
    public List<BiocharBatchResponse> getBiocharBatches(UUID siteId, PyrolysisStatus status) {
        return workflowService.getBiocharBatches(siteId, status);
    }

    @Override
    public BiocharBatchResponse createBiocharBatch(UUID siteId, CreateBiocharBatchRequest request) {
        return workflowService.createBiocharBatch(siteId, request);
    }

    @Override
    public BiocharBatchResponse updateBiocharBatch(UUID biocharId, UpdateBiocharBatchRequest request) {
        return workflowService.updateBiocharBatch(biocharId, request);
    }

    @Override
    public void deleteBiocharBatch(UUID biocharId) {
        workflowService.deleteBiocharBatch(biocharId);
    }

    @Override
    public List<EnrichmentBatchResponse> getEnrichmentBatches(UUID siteId, EnrichmentStatus status) {
        return workflowService.getEnrichmentBatches(siteId, status);
    }

    @Override
    public EnrichmentBatchResponse createEnrichmentBatch(UUID siteId, CreateEnrichmentBatchRequest request) {
        return workflowService.createEnrichmentBatch(siteId, request);
    }

    @Override
    public EnrichmentBatchResponse updateEnrichmentStatus(UUID enrichmentId, UpdateEnrichmentStatusRequest request) {
        return workflowService.updateEnrichmentStatus(enrichmentId, request);
    }

    @Override
    public void deleteEnrichmentBatch(UUID enrichmentId) {
        workflowService.deleteEnrichmentBatch(enrichmentId);
    }

    @Override
    public List<EnrichmentResultResponse> getEnrichmentResults(UUID enrichmentId) {
        return workflowService.getEnrichmentResults(enrichmentId);
    }

    @Override
    public EnrichmentResultResponse addEnrichmentResult(UUID enrichmentId, CreateEnrichmentResultRequest request) {
        return workflowService.addEnrichmentResult(enrichmentId, request);
    }
}
