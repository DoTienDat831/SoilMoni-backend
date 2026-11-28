package com.example.soil_manager.model.farm.dto;

import java.util.UUID;
import java.math.BigDecimal;
import java.util.List;

public record SiteResponse(
        UUID siteId,
        String name,
        String address,
        BigDecimal areaM2,
        Integer plantCount,
        String status,
        List<PlotResponse> plots
) {
}
