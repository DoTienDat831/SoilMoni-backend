package com.example.soil_manager.rest;

import com.example.soil_manager.model.iot.dto.PlotLatestReadingsResponse;
import com.example.soil_manager.model.iot.dto.PlotReadingHistoryResponse;
import com.example.soil_manager.model.iot.enums.SensorType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api")
public interface SoilReadingRest {

    @GetMapping("/sites/{siteId}/readings/latest")
    List<PlotLatestReadingsResponse> getLatestForSite(@PathVariable UUID siteId);

    @GetMapping("/plots/{plotId}/readings/latest")
    PlotLatestReadingsResponse getLatestForPlot(@PathVariable UUID plotId);

    @GetMapping("/plots/{plotId}/readings")
    PlotReadingHistoryResponse getPlotHistory(
            @PathVariable UUID plotId,
            @RequestParam SensorType sensorType,
            @RequestParam(defaultValue = "24") int hours,
            @RequestParam(defaultValue = "200") int limit
    );
}
