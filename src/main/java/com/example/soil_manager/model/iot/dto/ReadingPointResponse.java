package com.example.soil_manager.model.iot.dto;

import com.example.soil_manager.model.iot.enums.ReadingQuality;
import com.example.soil_manager.model.iot.enums.ReadingSource;

import java.math.BigDecimal;
import java.time.Instant;

public record ReadingPointResponse(
        Instant measuredAt,
        BigDecimal value,
        ReadingQuality quality,
        ReadingSource source
) {}
