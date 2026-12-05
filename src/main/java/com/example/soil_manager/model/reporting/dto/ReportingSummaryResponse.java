package com.example.soil_manager.model.reporting.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReportingSummaryResponse(
        UUID siteId,
        String siteName,
        UUID experimentId,
        String cropSeason,
        UUID treatmentId,
        String modelLabel,
        int plotCount,
        int activeSensorPlots,
        Instant computedAt,
        List<KpiItemResponse> technical,
        List<KpiItemResponse> economic,
        List<KpiItemResponse> environmental
) {}
