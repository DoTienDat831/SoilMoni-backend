package com.example.soil_manager.model.experiment.dto;

import com.example.soil_manager.model.experiment.entity.Treatment;
import com.example.soil_manager.model.experiment.enums.AmendmentType;

import java.math.BigDecimal;
import java.util.UUID;

public record TreatmentResponse(
        UUID treatmentId,
        UUID experimentId,
        String code,
        String name,
        boolean control,
        AmendmentType amendmentType,
        BigDecimal biocharDoseValue,
        String biocharDoseUnit,
        String formulaNotes
) {
    public static TreatmentResponse from(Treatment treatment) {
        return new TreatmentResponse(
                treatment.getTreatmentId(),
                treatment.getExperiment().getExperimentId(),
                treatment.getCode(),
                treatment.getName(),
                treatment.isControl(),
                treatment.getAmendmentType(),
                treatment.getBiocharDoseValue(),
                treatment.getBiocharDoseUnit(),
                treatment.getFormulaNotes()
        );
    }
}
