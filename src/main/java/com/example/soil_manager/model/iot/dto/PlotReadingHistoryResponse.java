package com.example.soil_manager.model.iot.dto;

import com.example.soil_manager.model.iot.enums.SensorType;

import java.util.List;
import java.util.UUID;

public record PlotReadingHistoryResponse(
        UUID plotId,
        SensorType sensorType,
        String unit,
        List<ReadingPointResponse> points
) {}
