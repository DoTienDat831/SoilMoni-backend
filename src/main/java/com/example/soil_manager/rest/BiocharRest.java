package com.example.soil_manager.rest;

import com.example.soil_manager.model.biochar.dto.*;
import com.example.soil_manager.model.biochar.enums.EnrichmentStatus;
import com.example.soil_manager.model.biochar.enums.PyrolysisStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api")
public interface BiocharRest {

    // 1. Feedstock
    @GetMapping("/sites/{siteId}/feedstock-batches")
    List<FeedstockBatchResponse> getFeedstockBatches(@PathVariable UUID siteId);

    @PostMapping("/sites/{siteId}/feedstock-batches")
    @ResponseStatus(HttpStatus.CREATED)
    FeedstockBatchResponse createFeedstockBatch(
            @PathVariable UUID siteId,
            @Valid @RequestBody CreateFeedstockBatchRequest request
    );

    @DeleteMapping("/feedstock-batches/{feedstockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFeedstockBatch(@PathVariable UUID feedstockId);

    // 2. Biochar (Pyrolysis)
    @GetMapping("/sites/{siteId}/biochar-batches")
    List<BiocharBatchResponse> getBiocharBatches(
            @PathVariable UUID siteId,
            @RequestParam(required = false) PyrolysisStatus status
    );

    @PostMapping("/sites/{siteId}/biochar-batches")
    @ResponseStatus(HttpStatus.CREATED)
    BiocharBatchResponse createBiocharBatch(
            @PathVariable UUID siteId,
            @Valid @RequestBody CreateBiocharBatchRequest request
    );

    @PatchMapping("/biochar-batches/{biocharId}")
    BiocharBatchResponse updateBiocharBatch(
            @PathVariable UUID biocharId,
            @Valid @RequestBody UpdateBiocharBatchRequest request
    );

    @DeleteMapping("/biochar-batches/{biocharId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBiocharBatch(@PathVariable UUID biocharId);

    // 3. Enrichment
    @GetMapping("/sites/{siteId}/enrichment-batches")
    List<EnrichmentBatchResponse> getEnrichmentBatches(
            @PathVariable UUID siteId,
            @RequestParam(required = false) EnrichmentStatus status
    );

    @PostMapping("/sites/{siteId}/enrichment-batches")
    @ResponseStatus(HttpStatus.CREATED)
    EnrichmentBatchResponse createEnrichmentBatch(
            @PathVariable UUID siteId,
            @Valid @RequestBody CreateEnrichmentBatchRequest request
    );

    @PatchMapping("/enrichment-batches/{enrichmentId}/status")
    EnrichmentBatchResponse updateEnrichmentStatus(
            @PathVariable UUID enrichmentId,
            @Valid @RequestBody UpdateEnrichmentStatusRequest request
    );

    @DeleteMapping("/enrichment-batches/{enrichmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteEnrichmentBatch(@PathVariable UUID enrichmentId);

    // 4. Enrichment Results (QC)
    @GetMapping("/enrichment-batches/{enrichmentId}/results")
    List<EnrichmentResultResponse> getEnrichmentResults(@PathVariable UUID enrichmentId);

    @PostMapping("/enrichment-batches/{enrichmentId}/results")
    @ResponseStatus(HttpStatus.CREATED)
    EnrichmentResultResponse addEnrichmentResult(
            @PathVariable UUID enrichmentId,
            @Valid @RequestBody CreateEnrichmentResultRequest request
    );
}
