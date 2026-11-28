package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.iot.dto.AssignDeviceRequest;
import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import com.example.soil_manager.model.iot.service.PlotDeviceService;
import com.example.soil_manager.rest.PlotDeviceRest;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class PlotDeviceRestImpl implements PlotDeviceRest {
    private final PlotDeviceService plotDeviceService;

    public PlotDeviceRestImpl(PlotDeviceService plotDeviceService) {
        this.plotDeviceService = plotDeviceService;
    }

    @Override
    public IoTDeviceResponse assign(UUID plotId, AssignDeviceRequest request) {
        return plotDeviceService.assign(plotId, request.deviceId());
    }

    @Override
    public IoTDeviceResponse unassign(UUID plotId, UUID deviceId) {
        return plotDeviceService.unassign(plotId, deviceId);
    }
}
