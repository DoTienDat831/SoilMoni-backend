package com.example.soil_manager.rest;

import com.example.soil_manager.model.iot.dto.AssignDeviceRequest;
import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.UUID;

@RequestMapping("/api/plots/{plotId}/devices")
public interface PlotDeviceRest {
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    IoTDeviceResponse assign(@PathVariable UUID plotId, @Valid @RequestBody AssignDeviceRequest request);

    @DeleteMapping("/{deviceId}")
    IoTDeviceResponse unassign(@PathVariable UUID plotId, @PathVariable UUID deviceId);
}
