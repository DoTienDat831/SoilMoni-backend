package com.example.soil_manager.model.iam.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        UserResponse user
) {}
