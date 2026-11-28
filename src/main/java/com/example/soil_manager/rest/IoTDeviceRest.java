package com.example.soil_manager.rest;

import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

@RequestMapping("/api/devices")
public interface IoTDeviceRest {
    @GetMapping
    List<IoTDeviceResponse> getMyDevices();

    @PostMapping("/purchase")
    @ResponseStatus(HttpStatus.CREATED)
    IoTDeviceResponse purchaseSoilSense();
}
