package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.enums.QualityAction;
import com.example.soil_manager.model.dataquality.enums.QualityRuleType;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateQualityRuleRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        @NotNull QualityRuleType ruleType,
        SensorType sensorType,
        BigDecimal minValue,
        BigDecimal maxValue,
        BigDecimal maxDelta,
        Integer windowMinutes,
        QualityAction actionOnFail,
        Boolean enabled
) {}
