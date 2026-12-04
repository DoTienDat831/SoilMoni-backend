package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.iot.dto.PlotLatestReadingsResponse;
import com.example.soil_manager.model.iot.dto.PlotReadingHistoryResponse;
import com.example.soil_manager.model.iot.enums.SensorType;
import com.example.soil_manager.model.iot.service.SoilReadingService;
import com.example.soil_manager.rest.SoilReadingRest;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class SoilReadingRestImpl implements SoilReadingRest {

    private final SoilReadingService readingService;

    public SoilReadingRestImpl(SoilReadingService readingService) {
        this.readingService = readingService;
    }

    @Override
    public List<PlotLatestReadingsResponse> getLatestForSite(UUID siteId) {
        return readingService.getLatestForSite(siteId);
    }

    @Override
    public PlotLatestReadingsResponse getLatestForPlot(UUID plotId) {
        return readingService.getLatestForPlot(plotId);
    }

    @Override
    public PlotReadingHistoryResponse getPlotHistory(UUID plotId, SensorType sensorType, int hours, int limit) {
        return readingService.getPlotHistory(plotId, sensorType, hours, limit);
    }
}
