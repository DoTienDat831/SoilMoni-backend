package com.example.soil_manager.model.iot;

import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.entity.Gateway;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "sensor_nodes", schema = "iot", uniqueConstraints = {
        @UniqueConstraint(name = "uk_sensor_node_plot", columnNames = "plot_id")
})
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class SensorNode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "node_id", nullable = false, updatable = false)
    private UUID nodeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gateway_id")
    private Gateway gateway;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id")
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plot_id")
    private Plot plot;

    @Column(name = "device_code", nullable = false, unique = true, length = 100)
    private String deviceCode;

    @Column(name = "name", length = 150)
    private String name;

    @Column(name = "model", length = 150)
    private String model;

    @Column(name = "credential_hash", length = 255)
    private String credentialHash;

    @Column(name = "device_pin", length = 6)
    private String devicePin;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private IoTStatus status = IoTStatus.PENDING;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SensorNode(String deviceCode, String name, String model, String credentialHash) {
        this.deviceCode = requireText(deviceCode, "Device code is required");
        this.name = name;
        this.model = model;
        this.credentialHash = credentialHash;
        this.status = IoTStatus.PENDING;
    }

    public SensorNode(String deviceCode, String name, String model, String credentialHash, String devicePin, User owner) {
        this(deviceCode, name, model, credentialHash, owner);
        this.devicePin = requireText(devicePin, "Device PIN is required");
        if (this.devicePin.length() != 6) throw new IllegalArgumentException("Device PIN must contain six digits");
    }

    public SensorNode(String deviceCode, String name, String model, String credentialHash, User owner) {
        this(deviceCode, name, model, credentialHash);
        this.owner = Objects.requireNonNull(owner, "Device owner is required");
    }

    /** Claim a pre-registered device for this user after the device code has been verified. */
    public void connectToWorkspace(User user) {
        Objects.requireNonNull(user, "Workspace user is required");
        if (owner != null && owner.getId() != null && !Objects.equals(owner.getId(), user.getId())) {
            throw new IllegalArgumentException("This device belongs to another workspace");
        }
        owner = user;
        status = IoTStatus.ACTIVE;
        markSeen();
    }

    public void assignToPlot(Plot targetPlot) {
        Objects.requireNonNull(targetPlot, "Plot is required");
        if (status == IoTStatus.ERROR) throw new IllegalStateException("A device in error state cannot be assigned");
        if (owner == null) throw new IllegalStateException("Device must be connected to a workspace before assignment");
        User plotOwner = targetPlot.getSite().getOwner();
        if (plotOwner != null && owner.getId() != null && !Objects.equals(owner.getId(), plotOwner.getId())) {
            throw new IllegalArgumentException("Device and plot must belong to the same workspace");
        }
        this.plot = targetPlot;
    }

    public void unassignFromPlot() {
        this.plot = null;
    }

    public void connectThrough(Gateway targetGateway) {
        Objects.requireNonNull(targetGateway, "Gateway is required");
        if (owner == null) throw new IllegalStateException("Device must be connected to a workspace first");
        if (!Objects.equals(owner.getId(), targetGateway.getOwner().getId())) {
            throw new IllegalArgumentException("Device and gateway must belong to the same workspace");
        }
        this.gateway = targetGateway;
    }

    public void markSeen() {
        this.lastSeenAt = Instant.now();
        if (this.status == IoTStatus.PENDING) this.status = IoTStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = IoTStatus.INACTIVE;
    }

    public void markError() {
        this.status = IoTStatus.ERROR;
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
