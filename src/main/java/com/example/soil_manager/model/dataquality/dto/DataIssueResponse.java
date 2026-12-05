package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.entity.DataIssue;
import com.example.soil_manager.model.dataquality.enums.IssueSeverity;
import com.example.soil_manager.model.dataquality.enums.IssueStatus;
import com.example.soil_manager.model.dataquality.enums.IssueType;

import java.time.Instant;
import java.util.UUID;

public record DataIssueResponse(
        UUID issueId,
        UUID siteId,
        UUID ruleId,
        String ruleCode,
        UUID plotId,
        String plotName,
        Long readingId,
        IssueType issueType,
        IssueSeverity severity,
        IssueStatus status,
        String observedValue,
        String expectedRange,
        String summary,
        Instant detectedAt,
        Instant resolvedAt,
        String resolutionNote
) {
    public static DataIssueResponse from(DataIssue i) {
        return new DataIssueResponse(
                i.getIssueId(),
                i.getSite().getSiteId(),
                i.getRule() == null ? null : i.getRule().getRuleId(),
                i.getRule() == null ? null : i.getRule().getRuleCode(),
                i.getPlot() == null ? null : i.getPlot().getPlotId(),
                i.getPlot() == null ? null : i.getPlot().getName(),
                i.getReadingId(),
                i.getIssueType(),
                i.getSeverity(),
                i.getStatus(),
                i.getObservedValue(),
                i.getExpectedRange(),
                i.getSummary(),
                i.getDetectedAt(),
                i.getResolvedAt(),
                i.getResolutionNote()
        );
    }
}
