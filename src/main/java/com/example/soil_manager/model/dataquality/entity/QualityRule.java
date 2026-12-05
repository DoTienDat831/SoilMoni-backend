package com.example.soil_manager.model.dataquality.entity;

import com.example.soil_manager.model.dataquality.enums.QualityAction;
import com.example.soil_manager.model.dataquality.enums.QualityRuleType;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "quality_rules", schema = "data_quality", uniqueConstraints = {
        @UniqueConstraint(name = "uk_quality_rule_site_code", columnNames = {"site_id", "rule_code"})
}, indexes = {
        @Index(name = "ix_quality_rule_site", columnList = "site_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QualityRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "rule_id", nullable = false, updatable = false)
    private UUID ruleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @Column(name = "rule_code", nullable = false, length = 30)
    private String ruleCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 30)
    private QualityRuleType ruleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "sensor_type", length = 40)
    private SensorType sensorType;

    @Column(name = "min_value", precision = 14, scale = 4)
    private BigDecimal minValue;

    @Column(name = "max_value", precision = 14, scale = 4)
    private BigDecimal maxValue;

    @Column(name = "max_delta", precision = 14, scale = 4)
    private BigDecimal maxDelta;

    @Column(name = "window_minutes")
    private Integer windowMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_on_fail", nullable = false, length = 20)
    private QualityAction actionOnFail = QualityAction.FLAG;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public QualityRule(
            Site site,
            String ruleCode,
            String name,
            String description,
            QualityRuleType ruleType,
            SensorType sensorType,
            BigDecimal minValue,
            BigDecimal maxValue,
            BigDecimal maxDelta,
            Integer windowMinutes,
            QualityAction actionOnFail,
            boolean enabled
    ) {
        this.site = Objects.requireNonNull(site, "Site is required");
        if (ruleCode == null || ruleCode.isBlank()) throw new IllegalArgumentException("Rule code is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Rule name is required");
        this.ruleCode = ruleCode.trim().toUpperCase(java.util.Locale.ROOT);
        this.name = name.trim();
        this.description = description == null ? null : description.trim();
        this.ruleType = Objects.requireNonNull(ruleType, "Rule type is required");
        this.sensorType = sensorType;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.maxDelta = maxDelta;
        this.windowMinutes = windowMinutes;
        this.actionOnFail = actionOnFail == null ? QualityAction.FLAG : actionOnFail;
        this.enabled = enabled;
        this.updatedAt = Instant.now();
    }

    public void update(
            String name,
            String description,
            BigDecimal minValue,
            BigDecimal maxValue,
            BigDecimal maxDelta,
            Integer windowMinutes,
            QualityAction actionOnFail,
            Boolean enabled
    ) {
        if (name != null && !name.isBlank()) this.name = name.trim();
        if (description != null) this.description = description.trim();
        if (minValue != null) this.minValue = minValue;
        if (maxValue != null) this.maxValue = maxValue;
        if (maxDelta != null) this.maxDelta = maxDelta;
        if (windowMinutes != null) this.windowMinutes = windowMinutes;
        if (actionOnFail != null) this.actionOnFail = actionOnFail;
        if (enabled != null) this.enabled = enabled;
        this.updatedAt = Instant.now();
    }

    @PrePersist
    @PreUpdate
    protected void touch() {
        if (updatedAt == null) updatedAt = Instant.now();
    }
}
