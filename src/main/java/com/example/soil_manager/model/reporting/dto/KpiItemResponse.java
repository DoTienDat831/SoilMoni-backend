package com.example.soil_manager.model.reporting.dto;

import com.example.soil_manager.model.reporting.enums.ReportCategory;

import java.math.BigDecimal;

public record KpiItemResponse(
        String kpiCode,
        ReportCategory category,
        String label,
        BigDecimal metricValue,
        String displayValue,
        String unit,
        String deltaText
) {}
