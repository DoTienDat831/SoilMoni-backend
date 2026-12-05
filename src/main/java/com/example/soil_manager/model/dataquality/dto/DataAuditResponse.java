package com.example.soil_manager.model.dataquality.dto;

import com.example.soil_manager.model.dataquality.entity.DataAudit;
import com.example.soil_manager.model.dataquality.enums.AuditActorType;

import java.time.Instant;
import java.util.UUID;

public record DataAuditResponse(
        UUID auditId,
        UUID siteId,
        Instant occurredAt,
        AuditActorType actorType,
        String actorName,
        String action,
        String targetSummary,
        String resultLabel,
        String beforeValue,
        String afterValue,
        String referenceId
) {
    public static DataAuditResponse from(DataAudit a) {
        return new DataAuditResponse(
                a.getAuditId(),
                a.getSite().getSiteId(),
                a.getOccurredAt(),
                a.getActorType(),
                a.getActorName(),
                a.getAction(),
                a.getTargetSummary(),
                a.getResultLabel(),
                a.getBeforeValue(),
                a.getAfterValue(),
                a.getReferenceId()
        );
    }
}
