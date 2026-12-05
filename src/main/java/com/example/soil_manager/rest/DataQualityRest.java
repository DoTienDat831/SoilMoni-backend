package com.example.soil_manager.rest;

import com.example.soil_manager.model.dataquality.dto.*;
import com.example.soil_manager.model.dataquality.enums.IssueStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api")
public interface DataQualityRest {

    @GetMapping("/sites/{siteId}/data-quality/overview")
    DataQualityOverviewResponse getOverview(
            @PathVariable UUID siteId,
            @RequestParam(defaultValue = "7") int days
    );

    @PostMapping("/sites/{siteId}/data-quality/run")
    QualityCheckResponse runCheck(@PathVariable UUID siteId);

    @GetMapping("/sites/{siteId}/quality-rules")
    List<QualityRuleResponse> getRules(@PathVariable UUID siteId);

    @PostMapping("/sites/{siteId}/quality-rules")
    @ResponseStatus(HttpStatus.CREATED)
    QualityRuleResponse createRule(
            @PathVariable UUID siteId,
            @Valid @RequestBody CreateQualityRuleRequest request
    );

    @PatchMapping("/quality-rules/{ruleId}")
    QualityRuleResponse updateRule(
            @PathVariable UUID ruleId,
            @Valid @RequestBody UpdateQualityRuleRequest request
    );

    @DeleteMapping("/quality-rules/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteRule(@PathVariable UUID ruleId);

    @GetMapping("/sites/{siteId}/data-issues")
    List<DataIssueResponse> getIssues(
            @PathVariable UUID siteId,
            @RequestParam(required = false) IssueStatus status
    );

    @PatchMapping("/data-issues/{issueId}")
    DataIssueResponse resolveIssue(
            @PathVariable UUID issueId,
            @Valid @RequestBody ResolveDataIssueRequest request
    );

    @GetMapping("/sites/{siteId}/data-audit")
    List<DataAuditResponse> getAuditLogs(
            @PathVariable UUID siteId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String filter
    );

    @GetMapping("/sites/{siteId}/data-audit/export")
    ResponseEntity<byte[]> exportAuditCsv(@PathVariable UUID siteId);
}
