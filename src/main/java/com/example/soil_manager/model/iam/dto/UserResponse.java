package com.example.soil_manager.model.iam.dto;

import com.example.soil_manager.model.iam.enums.UserTypes;

public record UserResponse(
        Long id,
        String username,
        String email,
        String fullName,
        UserTypes plan) {}
