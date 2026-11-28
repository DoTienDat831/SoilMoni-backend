package com.example.soil_manager.model.iot;

import com.example.soil_manager.model.iot.enums.IoTStatus;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "sensors", schema = "iot", uniqueConstraints =
        @UniqueConstraint(name = "uk_sensor_node_channel", columnNames = {"node_id", "channel_code"}))
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class Sensor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "sensor_id", nullable = false, updatable = false)
    private UUID sensorId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "node_id", nullable = false)
    private SensorNode node;

    @Enumerated(EnumType.STRING)
    @Column(name = "sensor_type", nullable = false, length = 40)
    private SensorType sensorType;

    @Column(name = "channel_code", nullable = false, length = 80)
    private String channelCode;

    @Column(name = "name", length = 150)
    private String name;

    @Column(name = "unit", nullable = false, length = 30)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private IoTStatus status = IoTStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Sensor(SensorNode node, SensorType sensorType, String channelCode, String name, String unit) {
        this.node = Objects.requireNonNull(node, "Sensor node is required");
        this.sensorType = Objects.requireNonNull(sensorType, "Sensor type is required");
        this.channelCode = requireText(channelCode, "Channel code is required");
        this.name = name;
        this.unit = requireText(unit, "Sensor unit is required");
    }

    public void activate() { status = IoTStatus.ACTIVE; }
    public void deactivate() { status = IoTStatus.INACTIVE; }
    public boolean canRecord() { return status == IoTStatus.ACTIVE && node.getStatus() == IoTStatus.ACTIVE; }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
}
