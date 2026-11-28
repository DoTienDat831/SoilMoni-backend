package com.example.soil_manager.model.iot.entity;

import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.iot.enums.ReadingQuality;
import com.example.soil_manager.model.iot.enums.ReadingSource;
import com.example.soil_manager.model.iot.Sensor;
import com.example.soil_manager.model.iot.SensorConfig;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "sensor_readings", schema = "iot", uniqueConstraints = {
        @UniqueConstraint(name = "uk_sensor_reading_message", columnNames = {"sensor_id", "message_id"})
}, indexes = {
        @Index(name = "ix_sensor_reading_sensor_time", columnList = "sensor_id, measured_at"),
        @Index(name = "ix_sensor_reading_plot_time", columnList = "plot_id, measured_at")
})
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class SensorReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reading_id", nullable = false, updatable = false)
    private Long readingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sensor_id", nullable = false)
    private Sensor sensor;

    /** Plot assignment captured when this reading is recorded, so moving a node does not rewrite history. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plot_id")
    private Plot plot;

    @Column(name = "message_id", length = 150)
    private String messageId;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "value", nullable = false, precision = 14, scale = 6)
    private BigDecimal value;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality", nullable = false, length = 20)
    private ReadingQuality quality = ReadingQuality.VALID;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 20)
    private ReadingSource dataSource = ReadingSource.DEVICE;

    public SensorReading(Sensor sensor, String messageId, Instant measuredAt, BigDecimal rawValue,
                         SensorConfig config, ReadingSource dataSource) {
        this.sensor = Objects.requireNonNull(sensor, "Sensor is required");
        if (!sensor.canRecord()) throw new IllegalStateException("Sensor and node must be active to record readings");
        Objects.requireNonNull(measuredAt, "Measurement time is required");
        Objects.requireNonNull(rawValue, "Reading value is required");
        Objects.requireNonNull(config, "Sensor config is required");
        if (!config.appliesTo(sensor, measuredAt)) throw new IllegalArgumentException("Config does not apply to this sensor at measurement time");
        this.messageId = messageId == null || messageId.isBlank() ? null : messageId.trim();
        this.measuredAt = measuredAt;
        this.receivedAt = Instant.now();
        this.value = config.calibrate(rawValue);
        this.quality = config.isWithinConfiguredRange(value) ? ReadingQuality.VALID : ReadingQuality.SUSPECT;
        this.dataSource = dataSource == null ? ReadingSource.DEVICE : dataSource;
        this.plot = sensor.getNode().getPlot();
    }
}
