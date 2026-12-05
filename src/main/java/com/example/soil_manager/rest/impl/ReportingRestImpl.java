package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.reporting.dto.*;
import com.example.soil_manager.model.reporting.enums.ReportCategory;
import com.example.soil_manager.model.reporting.service.ReportingService;
import com.example.soil_manager.rest.ReportingRest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ReportingRestImpl implements ReportingRest {

    private final ReportingService reportingService;

    public ReportingRestImpl(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @Override
    public ReportingSummaryResponse getSummary(UUID siteId, UUID experimentId, UUID treatmentId) {
        return reportingService.getSummary(siteId, experimentId, treatmentId);
    }

    @Override
    public List<EconomicResultResponse> getEconomicResults(UUID experimentId) {
        return reportingService.getEconomicResults(experimentId);
    }

    @Override
    public EconomicResultResponse upsertEconomicResult(UUID experimentId, UpsertEconomicResultRequest request) {
        return reportingService.upsertEconomicResult(experimentId, request);
    }

    @Override
    public List<ReportResponse> getReports(UUID siteId, ReportCategory category) {
        return reportingService.getReports(siteId, category);
    }

    @Override
    public ReportResponse generateReport(UUID siteId, GenerateReportRequest request) {
        return reportingService.generateReport(siteId, request);
    }

    @Override
    public ResponseEntity<byte[]> downloadReport(UUID reportId) {
        ReportingService.DownloadedReport file = reportingService.downloadReport(reportId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.filename()).build().toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.content());
    }

    @Override
    public void deleteReport(UUID reportId) {
        reportingService.deleteReport(reportId);
    }
}
