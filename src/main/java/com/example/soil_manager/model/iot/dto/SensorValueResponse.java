package com.example.soil_manager.model.iot.dto;

import com.example.soil_manager.model.iot.enums.ReadingQuality;
import com.example.soil_manager.model.iot.enums.ReadingSource;
import com.example.soil_manager.model.iot.enums.SensorType;

import java.math.BigDecimal;
import java.time.Instant;

public record SensorValueResponse(
        SensorType sensorType,
        BigDecimal value,
        String unit,
        ReadingQuality quality,
        ReadingSource source,
        Instant measuredAt
) {}
