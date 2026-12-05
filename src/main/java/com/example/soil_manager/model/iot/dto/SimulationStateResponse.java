package com.example.soil_manager.model.iot.dto;

import java.time.Instant;
import java.util.UUID;

public record SimulationStateResponse(
        UUID siteId,
        Instant virtualNow,
        double offsetHours,
        double daysSinceWater,
        double daysSinceFertilizer,
        double daysSinceAmendment,
        int activeNodeCount,
        int generatedSnapshots
) {}
