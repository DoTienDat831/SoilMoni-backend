package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.model.iot.Sensor;
import com.example.soil_manager.model.iot.SensorConfig;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.entity.SensorReading;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import com.example.soil_manager.model.iot.enums.ReadingSource;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;

@Service
@Transactional
public class SimulatedReadingGenerator {

    private static final int BACKFILL_HOURS = 24;

    private final EntityManager entityManager;
    private final SensorProvisioningService provisioningService;
    private final boolean enabled;
    private final long intervalSeconds;

    public SimulatedReadingGenerator(
            EntityManager entityManager,
            SensorProvisioningService provisioningService,
            @Value("${simulation.enabled:true}") boolean enabled,
            @Value("${simulation.interval-ms:10000}") long intervalMs
    ) {
        this.entityManager = entityManager;
        this.provisioningService = provisioningService;
        this.enabled = enabled;
        this.intervalSeconds = Math.max(1L, intervalMs / 1000L);
    }

    @Scheduled(fixedRateString = "${simulation.interval-ms:10000}")
    public void generateScheduledTick() {
        if (!enabled) return;

        List<SensorNode> activeNodes = entityManager.createQuery(
                        "SELECT n FROM SensorNode n JOIN FETCH n.plot "
                                + "WHERE n.status = :status AND n.plot IS NOT NULL",
                        SensorNode.class)
                .setParameter("status", IoTStatus.ACTIVE)
                .getResultList();

        if (activeNodes.isEmpty()) return;

        long bucketEpoch = (Instant.now().getEpochSecond() / intervalSeconds) * intervalSeconds;
        Instant measuredAt = Instant.ofEpochSecond(bucketEpoch);

        for (SensorNode node : activeNodes) {
            recordSnapshot(node, measuredAt, "sim-" + bucketEpoch);
            node.markSeen();
        }
    }

    /** Seeds 24 hourly readings when an active device is linked to a plot with no history yet. */
    public void backfillIfEmpty(SensorNode node) {
        if (!enabled || node == null || node.getStatus() != IoTStatus.ACTIVE || node.getPlot() == null) {
            return;
        }
        UUID plotId = node.getPlot().getPlotId();
        Long existingCount = entityManager.createQuery(
                        "SELECT COUNT(r) FROM SensorReading r WHERE r.plot.plotId = :plotId",
                        Long.class)
                .setParameter("plotId", plotId)
                .getSingleResult();
        if (existingCount > 0) return;

        Instant now = Instant.now();
        long currentSecond = now.getEpochSecond();
        for (int hoursAgo = BACKFILL_HOURS; hoursAgo >= 1; hoursAgo--) {
            Instant pointTime = Instant.ofEpochSecond(currentSecond - hoursAgo * 3600L);
            recordSnapshot(node, pointTime, "sim-bf-" + pointTime.getEpochSecond());
        }
        Instant currentPoint = Instant.ofEpochSecond(currentSecond);
        recordSnapshot(node, currentPoint, "sim-bf-" + currentSecond);
        node.markSeen();
    }

    private void recordSnapshot(SensorNode node, Instant measuredAt, String messageId) {
        if (node.getStatus() != IoTStatus.ACTIVE || node.getPlot() == null) return;

        List<Sensor> sensors = provisioningService.ensureDefaultSensors(node);
        List<UUID> sensorIds = sensors.stream().map(Sensor::getSensorId).toList();
        if (sensorIds.isEmpty()) return;

        Map<UUID, SensorConfig> activeConfigs = loadActiveConfigs(sensorIds);
        UUID plotId = node.getPlot().getPlotId();

        for (Sensor sensor : sensors) {
            if (!sensor.canRecord()) continue;
            SensorConfig config = activeConfigs.get(sensor.getSensorId());
            if (config == null || !config.appliesTo(sensor, measuredAt)) continue;

            Long duplicate = entityManager.createQuery(
                            "SELECT COUNT(r) FROM SensorReading r "
                                    + "WHERE r.sensor.sensorId = :sensorId AND r.messageId = :messageId",
                            Long.class)
                    .setParameter("sensorId", sensor.getSensorId())
                    .setParameter("messageId", messageId)
                    .getSingleResult();
            if (duplicate > 0) continue;

            BigDecimal rawValue = sampleRawValue(plotId, sensor.getSensorType(), measuredAt);
            SensorReading reading = new SensorReading(
                    sensor,
                    messageId,
                    measuredAt,
                    rawValue,
                    config,
                    ReadingSource.SIMULATED
            );
            entityManager.persist(reading);
        }
    }

    private Map<UUID, SensorConfig> loadActiveConfigs(List<UUID> sensorIds) {
        List<SensorConfig> configs = entityManager.createQuery(
                        "SELECT c FROM SensorConfig c WHERE c.sensor.sensorId IN :sensorIds "
                                + "AND c.effectiveTo IS NULL ORDER BY c.version DESC",
                        SensorConfig.class)
                .setParameter("sensorIds", sensorIds)
                .getResultList();

        Map<UUID, SensorConfig> bySensor = new HashMap<>();
        for (SensorConfig config : configs) {
            bySensor.putIfAbsent(config.getSensor().getSensorId(), config);
        }
        return bySensor;
    }

    private BigDecimal sampleRawValue(UUID plotId, SensorType type, Instant measuredAt) {
        Random profile = new Random(plotId.getMostSignificantBits() ^ plotId.getLeastSignificantBits());
        double phase = profile.nextDouble() * 2.0 * Math.PI;
        double baseMoisture = 42.0 + profile.nextDouble() * 22.0;
        double basePh = 6.0 + profile.nextDouble() * 0.9;
        double baseEc = 0.8 + profile.nextDouble() * 0.6;
        double baseN = 85.0 + profile.nextDouble() * 50.0;
        double baseP = 32.0 + profile.nextDouble() * 24.0;
        double baseK = 125.0 + profile.nextDouble() * 75.0;
        double baseTemp = 21.0 + profile.nextDouble() * 4.0;

        long epochSec = measuredAt.getEpochSecond();
        double waterCycle = Math.sin(epochSec / 900.0 + phase);
        double nutrientCycle = Math.sin(epochSec / 7200.0 + phase);
        double diurnalCycle = Math.sin(((epochSec % 86400L) / 86400.0) * 2.0 * Math.PI - Math.PI / 2.0);

        Random noiseRng = new Random(Objects.hash(plotId, type.ordinal(), epochSec));
        double noise = (noiseRng.nextDouble() - 0.5) * 2.0;
        boolean anomaly = noiseRng.nextDouble() < 0.02;

        return switch (type) {
            case SOIL_PH -> {
                double val = basePh + 0.20 * nutrientCycle + 0.05 * noise + (anomaly ? 1.4 : 0.0);
                yield round(val, 2);
            }
            case SOIL_MOISTURE -> {
                double val = baseMoisture + 8.0 * waterCycle - 2.0 * diurnalCycle + 1.2 * noise + (anomaly ? -25.0 : 0.0);
                yield round(Math.max(5.0, Math.min(99.0, val)), 1);
            }
            case SOIL_EC -> {
                double val = baseEc - 0.12 * waterCycle + 0.04 * noise + (anomaly ? 1.2 : 0.0);
                yield round(Math.max(0.05, val), 2);
            }
            case SOIL_N -> {
                double val = baseN + 6.0 * nutrientCycle + 2.0 * noise + (anomaly ? 65.0 : 0.0);
                yield round(Math.max(0.0, val), 0);
            }
            case SOIL_P -> {
                double val = baseP + 3.0 * nutrientCycle + 1.0 * noise + (anomaly ? 35.0 : 0.0);
                yield round(Math.max(0.0, val), 0);
            }
            case SOIL_K -> {
                double val = baseK + 8.0 * nutrientCycle + 3.0 * noise + (anomaly ? 90.0 : 0.0);
                yield round(Math.max(0.0, val), 0);
            }
            case SOIL_TEMPERATURE -> {
                double val = baseTemp + 4.5 * diurnalCycle + 0.4 * noise + (anomaly ? 12.0 : 0.0);
                yield round(val, 1);
            }
            case OTHER -> round(50.0 + 5.0 * noise, 2);
        };
    }

    private BigDecimal round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
