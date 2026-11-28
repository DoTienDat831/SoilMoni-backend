package com.example.soil_manager.model.iot.entity;

import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "gateways", schema = "iot")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class Gateway {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "gateway_id", nullable = false, updatable = false)
    private UUID gatewayId;

    @Column(name = "gateway_code", nullable = false, unique = true, length = 100)
    private String gatewayCode;

    @Column(name = "name", length = 150)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private IoTStatus status = IoTStatus.PENDING;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Gateway(String gatewayCode, String name, User owner) {
        this.gatewayCode = requireText(gatewayCode, "Gateway code is required");
        this.name = name;
        this.owner = Objects.requireNonNull(owner, "Gateway owner is required");
        this.status = IoTStatus.PENDING;
    }

    public void activate() {
        this.status = IoTStatus.ACTIVE;
        markSeen();
    }

    public void markSeen() {
        this.lastSeenAt = Instant.now();
        if (this.status == IoTStatus.PENDING) this.status = IoTStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = IoTStatus.INACTIVE;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
}
