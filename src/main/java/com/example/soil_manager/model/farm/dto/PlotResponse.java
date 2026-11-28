package com.example.soil_manager.model.farm.dto;

import java.math.BigDecimal;
import java.util.UUID;
import com.example.soil_manager.model.iot.enums.IoTStatus;

public record PlotResponse(
        UUID plotId,
        String name,
        BigDecimal areaM2,
        Integer rowIndex,
        Integer columnIndex,
        String cropName,
        String soilType,
        String status,
        UUID deviceId,
        String deviceCode,
        String deviceName,
        IoTStatus deviceStatus
) {
}
