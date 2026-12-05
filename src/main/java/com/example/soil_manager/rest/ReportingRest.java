package com.example.soil_manager.rest;

import com.example.soil_manager.model.reporting.dto.*;
import com.example.soil_manager.model.reporting.enums.ReportCategory;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api")
public interface ReportingRest {

    @GetMapping("/sites/{siteId}/reporting/summary")
    ReportingSummaryResponse getSummary(
            @PathVariable UUID siteId,
            @RequestParam(required = false) UUID experimentId,
            @RequestParam(required = false) UUID treatmentId
    );

    @GetMapping("/experiments/{experimentId}/economic-results")
    List<EconomicResultResponse> getEconomicResults(@PathVariable UUID experimentId);

    @PutMapping("/experiments/{experimentId}/economic-results")
    EconomicResultResponse upsertEconomicResult(
            @PathVariable UUID experimentId,
            @Valid @RequestBody UpsertEconomicResultRequest request
    );

    @GetMapping("/sites/{siteId}/reports")
    List<ReportResponse> getReports(
            @PathVariable UUID siteId,
            @RequestParam(required = false) ReportCategory category
    );

    @PostMapping("/sites/{siteId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    ReportResponse generateReport(
            @PathVariable UUID siteId,
            @Valid @RequestBody GenerateReportRequest request
    );

    @GetMapping("/reports/{reportId}/download")
    ResponseEntity<byte[]> downloadReport(@PathVariable UUID reportId);

    @DeleteMapping("/reports/{reportId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteReport(@PathVariable UUID reportId);
}
