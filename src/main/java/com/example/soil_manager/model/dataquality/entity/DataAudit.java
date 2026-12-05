package com.example.soil_manager.model.dataquality.entity;

import com.example.soil_manager.model.dataquality.enums.AuditActorType;
import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "data_audit", schema = "data_quality", indexes = {
        @Index(name = "ix_data_audit_site_time", columnList = "site_id, occurred_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DataAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "audit_id", nullable = false, updatable = false)
    private UUID auditId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 30)
    private AuditActorType actorType;

    @Column(name = "actor_name", nullable = false, length = 150)
    private String actorName;

    @Column(name = "action", nullable = false, length = 120)
    private String action;

    @Column(name = "target_summary", nullable = false, length = 300)
    private String targetSummary;

    @Column(name = "result_label", nullable = false, length = 40)
    private String resultLabel;

    @Column(name = "before_value", length = 200)
    private String beforeValue;

    @Column(name = "after_value", length = 200)
    private String afterValue;

    @Column(name = "reference_id", length = 80)
    private String referenceId;

    public DataAudit(
            Site site,
            AuditActorType actorType,
            String actorName,
            String action,
            String targetSummary,
            String resultLabel,
            String beforeValue,
            String afterValue,
            String referenceId
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        this.occurredAt = Instant.now();
        this.actorType = actorType == null ? AuditActorType.SYSTEM : actorType;
        this.actorName = actorName == null || actorName.isBlank() ? "QC Engine" : actorName.trim();
        this.action = Objects.requireNonNull(action, "Action is required").trim();
        this.targetSummary = Objects.requireNonNull(targetSummary, "Target summary is required").trim();
        this.resultLabel = resultLabel == null || resultLabel.isBlank() ? "Logged" : resultLabel.trim();
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
        this.referenceId = referenceId;
    }
}
