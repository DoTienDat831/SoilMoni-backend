package com.example.soil_manager.model.iot.dto;

import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.enums.IoTStatus;

import java.time.Instant;
import java.util.UUID;

public record IoTDeviceResponse(
        UUID deviceId,
        String deviceCode,
        String pin,
        String name,
        String model,
        IoTStatus status,
        Instant lastSeenAt,
        UUID plotId,
        String plotName
) {
    public static IoTDeviceResponse from(SensorNode node) {
        UUID plotId = node.getPlot() == null ? null : node.getPlot().getPlotId();
        String plotName = node.getPlot() == null ? null : node.getPlot().getName();
        return new IoTDeviceResponse(node.getNodeId(), node.getDeviceCode(), node.getDevicePin(),
                node.getName(), node.getModel(), node.getStatus(), node.getLastSeenAt(), plotId, plotName);
    }
}
