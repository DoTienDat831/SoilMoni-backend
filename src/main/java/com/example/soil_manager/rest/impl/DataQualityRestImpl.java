package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.dataquality.dto.*;
import com.example.soil_manager.model.dataquality.enums.IssueStatus;
import com.example.soil_manager.model.dataquality.service.DataQualityService;
import com.example.soil_manager.rest.DataQualityRest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class DataQualityRestImpl implements DataQualityRest {

    private final DataQualityService dataQualityService;

    public DataQualityRestImpl(DataQualityService dataQualityService) {
        this.dataQualityService = dataQualityService;
    }

    @Override
    public DataQualityOverviewResponse getOverview(UUID siteId, int days) {
        return dataQualityService.getOverview(siteId, days);
    }

    @Override
    public QualityCheckResponse runCheck(UUID siteId) {
        return dataQualityService.runManualCheck(siteId);
    }

    @Override
    public List<QualityRuleResponse> getRules(UUID siteId) {
        return dataQualityService.getRules(siteId);
    }

    @Override
    public QualityRuleResponse createRule(UUID siteId, CreateQualityRuleRequest request) {
        return dataQualityService.createRule(siteId, request);
    }

    @Override
    public QualityRuleResponse updateRule(UUID ruleId, UpdateQualityRuleRequest request) {
        return dataQualityService.updateRule(ruleId, request);
    }

    @Override
    public void deleteRule(UUID ruleId) {
        dataQualityService.deleteRule(ruleId);
    }

    @Override
    public List<DataIssueResponse> getIssues(UUID siteId, IssueStatus status) {
        return dataQualityService.getIssues(siteId, status);
    }

    @Override
    public DataIssueResponse resolveIssue(UUID issueId, ResolveDataIssueRequest request) {
        return dataQualityService.resolveIssue(issueId, request);
    }

    @Override
    public List<DataAuditResponse> getAuditLogs(UUID siteId, String q, String filter) {
        return dataQualityService.getAuditLogs(siteId, q, filter);
    }

    @Override
    public ResponseEntity<byte[]> exportAuditCsv(UUID siteId) {
        byte[] csv = dataQualityService.exportAuditCsv(siteId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("data-audit-log.csv").build().toString())
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
