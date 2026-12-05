package com.example.soil_manager.model.biochar.dto;

import com.example.soil_manager.model.biochar.enums.EnrichmentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateEnrichmentStatusRequest(
        @NotNull EnrichmentStatus status
) {}
