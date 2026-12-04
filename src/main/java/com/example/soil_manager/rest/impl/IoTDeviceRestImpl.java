package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.iot.dto.ConnectDeviceRequest;
import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import com.example.soil_manager.model.iot.dto.PurchasedDeviceResponse;
import com.example.soil_manager.model.iot.service.IoTDeviceService;
import com.example.soil_manager.rest.IoTDeviceRest;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class IoTDeviceRestImpl implements IoTDeviceRest {
    private final IoTDeviceService deviceService;

    public IoTDeviceRestImpl(IoTDeviceService deviceService) { this.deviceService = deviceService; }

    @Override
    public List<IoTDeviceResponse> getMyDevices() { return deviceService.getMyDevices(); }

    @Override
    public PurchasedDeviceResponse purchaseSoilSense() { return deviceService.purchaseSoilSense(); }

    @Override
    public IoTDeviceResponse connectDevice(ConnectDeviceRequest request) {
        return deviceService.connectDevice(request);
    }
}
