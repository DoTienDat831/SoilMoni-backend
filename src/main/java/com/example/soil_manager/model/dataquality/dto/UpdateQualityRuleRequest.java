package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.enums.QualityAction;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateQualityRuleRequest(
        @Size(max = 150) String name,
        @Size(max = 500) String description,
        BigDecimal minValue,
        BigDecimal maxValue,
        BigDecimal maxDelta,
        Integer windowMinutes,
        QualityAction actionOnFail,
        Boolean enabled
) {}
