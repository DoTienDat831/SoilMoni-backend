package com.example.soil_manager.model.iot.dto;

import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.enums.IoTStatus;

import java.time.Instant;
import java.util.UUID;

public record PurchasedDeviceResponse(
        UUID deviceId,
        String deviceCode,
        String pin,
        String name,
        String model,
        IoTStatus status,
        Instant lastSeenAt
) {
    public static PurchasedDeviceResponse from(SensorNode node, String rawPin) {
        return new PurchasedDeviceResponse(
                node.getNodeId(),
                node.getDeviceCode(),
                rawPin,
                node.getName(),
                node.getModel(),
                node.getStatus(),
                node.getLastSeenAt()
        );
    }
}
