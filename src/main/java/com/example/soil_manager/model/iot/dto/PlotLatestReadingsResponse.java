package com.example.soil_manager.model.iot.dto;

import com.example.soil_manager.model.iot.enums.IoTStatus;
import com.example.soil_manager.model.iot.enums.SensorType;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record PlotLatestReadingsResponse(
        UUID plotId,
        String plotName,
        UUID deviceId,
        String deviceCode,
        IoTStatus deviceStatus,
        Instant lastMeasuredAt,
        Map<SensorType, SensorValueResponse> readings
) {}
