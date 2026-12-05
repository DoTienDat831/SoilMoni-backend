package com.example.soil_manager.model.reporting.dto;

import com.example.soil_manager.model.reporting.entity.ReportRecord;
import com.example.soil_manager.model.reporting.enums.ReportCategory;
import com.example.soil_manager.model.reporting.enums.ReportFormat;

import java.time.Instant;
import java.util.UUID;

public record ReportResponse(
        UUID reportId,
        UUID siteId,
        UUID experimentId,
        UUID treatmentId,
        String title,
        ReportCategory category,
        String cropSeason,
        String modelLabel,
        ReportFormat format,
        long fileSizeBytes,
        Instant createdAt
) {
    public static ReportResponse from(ReportRecord record) {
        return new ReportResponse(
                record.getReportId(),
                record.getSite().getSiteId(),
                record.getExperiment() == null ? null : record.getExperiment().getExperimentId(),
                record.getTreatment() == null ? null : record.getTreatment().getTreatmentId(),
                record.getTitle(),
                record.getCategory(),
                record.getCropSeason(),
                record.getModelLabel(),
                record.getFormat(),
                record.getFileSizeBytes(),
                record.getCreatedAt()
        );
    }
}
