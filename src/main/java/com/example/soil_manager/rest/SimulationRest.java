package com.example.soil_manager.rest;

import com.example.soil_manager.model.iot.dto.AdvanceSimulationRequest;
import com.example.soil_manager.model.iot.dto.SimulationActionRequest;
import com.example.soil_manager.model.iot.dto.SimulationStateResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RequestMapping("/api/sites/{siteId}/simulation")
public interface SimulationRest {

    @GetMapping("/state")
    SimulationStateResponse getState(@PathVariable UUID siteId);

    @PostMapping("/advance")
    SimulationStateResponse advanceTime(
            @PathVariable UUID siteId,
            @Valid @RequestBody AdvanceSimulationRequest request
    );

    @PostMapping("/action")
    SimulationStateResponse applyAction(
            @PathVariable UUID siteId,
            @Valid @RequestBody SimulationActionRequest request
    );

    @PostMapping("/reset")
    SimulationStateResponse reset(@PathVariable UUID siteId);
}
