package com.example.soil_manager.model.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnectDeviceRequest(
        @NotBlank @Size(max = 100) String deviceCode,
        @Size(max = 20) String pin
) {}
