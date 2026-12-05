package com.example.soil_manager.model.reporting.dto;

import com.example.soil_manager.model.reporting.enums.ReportCategory;
import com.example.soil_manager.model.reporting.enums.ReportFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record GenerateReportRequest(
        UUID experimentId,
        UUID treatmentId,
        @NotNull ReportCategory category,
        @NotNull ReportFormat format,
        @Size(max = 200) String title
) {}
