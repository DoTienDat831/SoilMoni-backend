package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.entity.QualityRule;
import com.example.soil_manager.model.dataquality.enums.QualityAction;
import com.example.soil_manager.model.dataquality.enums.QualityRuleType;
import com.example.soil_manager.model.iot.enums.SensorType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record QualityRuleResponse(
        UUID ruleId,
        UUID siteId,
        String ruleCode,
        String name,
        String description,
        QualityRuleType ruleType,
        SensorType sensorType,
        BigDecimal minValue,
        BigDecimal maxValue,
        BigDecimal maxDelta,
        Integer windowMinutes,
        QualityAction actionOnFail,
        boolean enabled,
        Instant updatedAt
) {
    public static QualityRuleResponse from(QualityRule r) {
        return new QualityRuleResponse(
                r.getRuleId(),
                r.getSite().getSiteId(),
                r.getRuleCode(),
                r.getName(),
                r.getDescription(),
                r.getRuleType(),
                r.getSensorType(),
                r.getMinValue(),
                r.getMaxValue(),
                r.getMaxDelta(),
                r.getWindowMinutes(),
                r.getActionOnFail(),
                r.isEnabled(),
                r.getUpdatedAt()
        );
    }
}
