package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.iot.dto.AdvanceSimulationRequest;
import com.example.soil_manager.model.iot.dto.SimulationActionRequest;
import com.example.soil_manager.model.iot.dto.SimulationStateResponse;
import com.example.soil_manager.model.iot.service.SimulatedReadingGenerator;
import com.example.soil_manager.rest.SimulationRest;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class SimulationRestImpl implements SimulationRest {

    private final SimulatedReadingGenerator generator;

    public SimulationRestImpl(SimulatedReadingGenerator generator) {
        this.generator = generator;
    }

    @Override
    public SimulationStateResponse getState(UUID siteId) {
        return generator.getState(siteId);
    }

    @Override
    public SimulationStateResponse advanceTime(UUID siteId, AdvanceSimulationRequest request) {
        return generator.advanceTime(siteId, request.hours(), request.stepHours());
    }

    @Override
    public SimulationStateResponse applyAction(UUID siteId, SimulationActionRequest request) {
        return generator.applyAction(siteId, request.action());
    }

    @Override
    public SimulationStateResponse reset(UUID siteId) {
        return generator.resetSimulation(siteId);
    }
}
