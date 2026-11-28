package com.example.soil_manager.model.iot;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "sensor_configs", schema = "iot", uniqueConstraints = {
        @UniqueConstraint(name = "uk_sensor_config_version", columnNames = {"sensor_id", "version"})
})
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class SensorConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "config_id", nullable = false, updatable = false)
    private UUID configId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sensor_id", nullable = false)
    private Sensor sensor;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "sampling_interval_seconds", nullable = false)
    private int samplingIntervalSeconds = 300;

    @Column(name = "calibration_offset", nullable = false, precision = 14, scale = 6)
    private BigDecimal calibrationOffset = BigDecimal.ZERO;

    @Column(name = "calibration_scale", nullable = false, precision = 14, scale = 6)
    private BigDecimal calibrationScale = BigDecimal.ONE;

    @Column(name = "min_value", precision = 14, scale = 6)
    private BigDecimal minValue;

    @Column(name = "max_value", precision = 14, scale = 6)
    private BigDecimal maxValue;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public SensorConfig(Sensor sensor, int version, int samplingIntervalSeconds,
                        BigDecimal calibrationOffset, BigDecimal calibrationScale,
                        BigDecimal minValue, BigDecimal maxValue, Instant effectiveFrom) {
        this.sensor = Objects.requireNonNull(sensor, "Sensor is required");
        if (version < 1) throw new IllegalArgumentException("Config version must be positive");
        if (samplingIntervalSeconds < 1) throw new IllegalArgumentException("Sampling interval must be positive");
        this.version = version;
        this.samplingIntervalSeconds = samplingIntervalSeconds;
        this.calibrationOffset = calibrationOffset == null ? BigDecimal.ZERO : calibrationOffset;
        this.calibrationScale = calibrationScale == null ? BigDecimal.ONE : calibrationScale;
        if (this.calibrationScale.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Calibration scale must be greater than zero");
        }
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.effectiveFrom = effectiveFrom == null ? Instant.now() : effectiveFrom;
        validateRange();
    }

    public BigDecimal calibrate(BigDecimal rawValue) {
        Objects.requireNonNull(rawValue, "Raw sensor value is required");
        return rawValue.multiply(calibrationScale).add(calibrationOffset);
    }

    public boolean appliesTo(Sensor candidate, Instant measuredAt) {
        boolean sameSensor = sensor == candidate
                || (sensor.getSensorId() != null && candidate.getSensorId() != null
                && sensor.getSensorId().equals(candidate.getSensorId()));
        return sameSensor
                && !measuredAt.isBefore(effectiveFrom)
                && (effectiveTo == null || measuredAt.isBefore(effectiveTo));
    }

    public boolean isWithinConfiguredRange(BigDecimal value) {
        if (minValue != null && value.compareTo(minValue) < 0) return false;
        return maxValue == null || value.compareTo(maxValue) <= 0;
    }

    public void closeAt(Instant time) {
        Objects.requireNonNull(time, "Effective end time is required");
        if (!time.isAfter(effectiveFrom)) throw new IllegalArgumentException("Config end must follow its start");
        effectiveTo = time;
    }

    @PrePersist
    protected void onCreate() {
        if (effectiveFrom == null) effectiveFrom = Instant.now();
        if (createdAt == null) createdAt = Instant.now();
        validateRange();
    }

    @PreUpdate
    protected void onUpdate() {
        if (effectiveTo != null && !effectiveTo.isAfter(effectiveFrom)) {
            throw new IllegalStateException("Config end must follow its start");
        }
        validateRange();
    }

    private void validateRange() {
        if (calibrationScale == null || calibrationScale.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Calibration scale must be greater than zero");
        }
        if (minValue != null && maxValue != null && minValue.compareTo(maxValue) > 0) {
            throw new IllegalArgumentException("Minimum value cannot exceed maximum value");
        }
    }
}
