package com.example.soil_manager.model.iot.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignDeviceRequest(@NotNull UUID deviceId) {
}
