package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iot.Sensor;
import com.example.soil_manager.model.iot.SensorConfig;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.dto.SimulationStateResponse;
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
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Transactional
public class SimulatedReadingGenerator {

    private static final int BACKFILL_HOURS = 24;

    private static final class SiteSimClock {
        long offsetSeconds = 0L;
        long lastWateredOffsetSec = 0L;
        long lastFertilizedOffsetSec = 0L;
        long lastAmendedOffsetSec = 0L;
    }

    private final Map<UUID, SiteSimClock> clocksBySite = new ConcurrentHashMap<>();
    private final EntityManager entityManager;
    private final SensorProvisioningService provisioningService;
    private final CurrentUserProvider currentUserProvider;
    private final boolean enabled;
    private final long intervalSeconds;

    public SimulatedReadingGenerator(
            EntityManager entityManager,
            SensorProvisioningService provisioningService,
            CurrentUserProvider currentUserProvider,
            @Value("${simulation.enabled:true}") boolean enabled,
            @Value("${simulation.interval-ms:10000}") long intervalMs
    ) {
        this.entityManager = entityManager;
        this.provisioningService = provisioningService;
        this.currentUserProvider = currentUserProvider;
        this.enabled = enabled;
        this.intervalSeconds = Math.max(1L, intervalMs / 1000L);
    }

    @Scheduled(fixedRateString = "${simulation.interval-ms:10000}")
    public void generateScheduledTick() {
        if (!enabled) return;

        List<SensorNode> activeNodes = entityManager.createQuery(
                        "SELECT n FROM SensorNode n JOIN FETCH n.plot p JOIN FETCH p.site "
                                + "WHERE n.status = :status AND n.plot IS NOT NULL",
                        SensorNode.class)
                .setParameter("status", IoTStatus.ACTIVE)
                .getResultList();

        if (activeNodes.isEmpty()) return;

        long nowEpoch = Instant.now().getEpochSecond();
        for (SensorNode node : activeNodes) {
            UUID siteId = node.getPlot().getSite().getSiteId();
            SiteSimClock clock = clockFor(siteId);
            long virtualEpoch = ((nowEpoch + clock.offsetSeconds) / intervalSeconds) * intervalSeconds;
            Instant measuredAt = Instant.ofEpochSecond(virtualEpoch);
            recordSnapshot(node, measuredAt, "sim-" + virtualEpoch, clock);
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

        SiteSimClock clock = clockFor(node.getPlot().getSite().getSiteId());
        long currentSecond = Instant.now().getEpochSecond() + clock.offsetSeconds;
        for (int hoursAgo = BACKFILL_HOURS; hoursAgo >= 1; hoursAgo--) {
            Instant pointTime = Instant.ofEpochSecond(currentSecond - hoursAgo * 3600L);
            recordSnapshot(node, pointTime, "sim-bf-" + pointTime.getEpochSecond(), clock);
        }
        Instant currentPoint = Instant.ofEpochSecond(currentSecond);
        recordSnapshot(node, currentPoint, "sim-bf-" + currentSecond, clock);
        node.markSeen();
    }

    // --- Time-Travel & Intervention Controls ---

    @Transactional(readOnly = true)
    public SimulationStateResponse getState(UUID siteId) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        SiteSimClock clock = clockFor(siteId);
        return toStateResponse(siteId, clock, 0);
    }

    public SimulationStateResponse advanceTime(UUID siteId, int hours, Integer stepHoursParam) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        int clampedHours = Math.max(1, Math.min(hours, 720));
        int stepHours = stepHoursParam == null || stepHoursParam < 1
                ? (clampedHours <= 24 ? 2 : clampedHours <= 168 ? 6 : 12)
                : Math.min(stepHoursParam, 24);

        SiteSimClock clock = clockFor(siteId);
        List<SensorNode> activeNodes = findActiveNodesForSite(siteId);

        long baseRealNow = Instant.now().getEpochSecond();
        long startOffset = clock.offsetSeconds;
        long targetOffset = startOffset + clampedHours * 3600L;
        int generatedSnapshots = 0;

        for (long stepOffset = startOffset + stepHours * 3600L; stepOffset <= targetOffset; stepOffset += stepHours * 3600L) {
            clock.offsetSeconds = stepOffset;
            Instant pointTime = Instant.ofEpochSecond(baseRealNow + stepOffset);
            String msgId = "sim-ff-" + pointTime.getEpochSecond();
            for (SensorNode node : activeNodes) {
                recordSnapshot(node, pointTime, msgId, clock);
                node.markSeen();
            }
            generatedSnapshots++;
        }

        if (clock.offsetSeconds < targetOffset) {
            clock.offsetSeconds = targetOffset;
            Instant pointTime = Instant.ofEpochSecond(baseRealNow + targetOffset);
            String msgId = "sim-ff-" + pointTime.getEpochSecond();
            for (SensorNode node : activeNodes) {
                recordSnapshot(node, pointTime, msgId, clock);
                node.markSeen();
            }
            generatedSnapshots++;
        }

        entityManager.flush();
        return toStateResponse(siteId, clock, generatedSnapshots);
    }

    public SimulationStateResponse applyAction(UUID siteId, String action) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        SiteSimClock clock = clockFor(siteId);
        String normalized = action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
        switch (normalized) {
            case "IRRIGATE" -> clock.lastWateredOffsetSec = clock.offsetSeconds;
            case "FERTILIZE" -> clock.lastFertilizedOffsetSec = clock.offsetSeconds;
            case "AMEND_SOIL", "LIME_BIOCHAR" -> clock.lastAmendedOffsetSec = clock.offsetSeconds;
            default -> throw new IllegalArgumentException("Unsupported simulation action: " + action);
        }

        // Advance 1 minute to record the immediate post-action sensor reading
        clock.offsetSeconds += 60L;
        Instant pointTime = Instant.ofEpochSecond(Instant.now().getEpochSecond() + clock.offsetSeconds);
        String msgId = "sim-act-" + pointTime.getEpochSecond();
        for (SensorNode node : findActiveNodesForSite(siteId)) {
            recordSnapshot(node, pointTime, msgId, clock);
            node.markSeen();
        }
        entityManager.flush();
        return toStateResponse(siteId, clock, 1);
    }

    public SimulationStateResponse resetSimulation(UUID siteId) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        clocksBySite.put(siteId, new SiteSimClock());

        // Remove simulated readings generated beyond real current time
        entityManager.createQuery(
                        "DELETE FROM SensorReading r WHERE r.plot.plotId IN "
                                + "(SELECT p.plotId FROM Plot p WHERE p.site.siteId = :siteId) "
                                + "AND r.dataSource = :source AND r.measuredAt > :now")
                .setParameter("siteId", siteId)
                .setParameter("source", ReadingSource.SIMULATED)
                .setParameter("now", Instant.now())
                .executeUpdate();
        entityManager.flush();
        return toStateResponse(siteId, clockFor(siteId), 0);
    }

    private SimulationStateResponse toStateResponse(UUID siteId, SiteSimClock clock, int generatedSnapshots) {
        Instant virtualNow = Instant.now().plusSeconds(clock.offsetSeconds);
        double offsetHours = BigDecimal.valueOf(clock.offsetSeconds / 3600.0).setScale(1, RoundingMode.HALF_UP).doubleValue();
        double daysSinceWater = Math.max(0.0, (clock.offsetSeconds - clock.lastWateredOffsetSec) / 86400.0);
        double daysSinceFert = Math.max(0.0, (clock.offsetSeconds - clock.lastFertilizedOffsetSec) / 86400.0);
        double daysSinceAmend = Math.max(0.0, (clock.offsetSeconds - clock.lastAmendedOffsetSec) / 86400.0);
        int activeNodeCount = findActiveNodesForSite(siteId).size();

        return new SimulationStateResponse(
                siteId,
                virtualNow,
                offsetHours,
                BigDecimal.valueOf(daysSinceWater).setScale(1, RoundingMode.HALF_UP).doubleValue(),
                BigDecimal.valueOf(daysSinceFert).setScale(1, RoundingMode.HALF_UP).doubleValue(),
                BigDecimal.valueOf(daysSinceAmend).setScale(1, RoundingMode.HALF_UP).doubleValue(),
                activeNodeCount,
                generatedSnapshots
        );
    }

    private SiteSimClock clockFor(UUID siteId) {
        return clocksBySite.computeIfAbsent(siteId, k -> new SiteSimClock());
    }

    private List<SensorNode> findActiveNodesForSite(UUID siteId) {
        return entityManager.createQuery(
                        "SELECT n FROM SensorNode n JOIN FETCH n.plot p JOIN FETCH p.site "
                                + "WHERE p.site.siteId = :siteId AND n.status = :status",
                        SensorNode.class)
                .setParameter("siteId", siteId)
                .setParameter("status", IoTStatus.ACTIVE)
                .getResultList();
    }

    private Site requireOwnedSite(UUID siteId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT s FROM Site s WHERE s.siteId = :siteId AND s.owner.id = :ownerId", Site.class)
                .setParameter("siteId", siteId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Site not found"));
    }

    private void recordSnapshot(SensorNode node, Instant measuredAt, String messageId, SiteSimClock clock) {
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

            BigDecimal rawValue = sampleRawValue(plotId, sensor.getSensorType(), measuredAt, clock);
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

    private BigDecimal sampleRawValue(UUID plotId, SensorType type, Instant measuredAt, SiteSimClock clock) {
        Random profile = new Random(plotId.getMostSignificantBits() ^ plotId.getLeastSignificantBits());
        double phase = profile.nextDouble() * 2.0 * Math.PI;
        double baseMoisture = 52.0 + profile.nextDouble() * 14.0;
        double basePh = 6.2 + profile.nextDouble() * 0.6;
        double baseEc = 0.9 + profile.nextDouble() * 0.45;
        double baseN = 100.0 + profile.nextDouble() * 35.0;
        double baseP = 38.0 + profile.nextDouble() * 18.0;
        double baseK = 145.0 + profile.nextDouble() * 50.0;
        double baseTemp = 22.0 + profile.nextDouble() * 4.0;

        long epochSec = measuredAt.getEpochSecond();
        double waterCycle = Math.sin(epochSec / 3600.0 + phase);
        double nutrientCycle = Math.sin(epochSec / 14400.0 + phase);
        double diurnalCycle = Math.sin(((epochSec % 86400L) / 86400.0) * 2.0 * Math.PI - Math.PI / 2.0);

        // Realistic no-action degradation over simulated days
        double daysSinceWater = Math.max(0.0, (clock.offsetSeconds - clock.lastWateredOffsetSec) / 86400.0);
        double daysSinceFert = Math.max(0.0, (clock.offsetSeconds - clock.lastFertilizedOffsetSec) / 86400.0);
        double daysSinceAmend = Math.max(0.0, (clock.offsetSeconds - clock.lastAmendedOffsetSec) / 86400.0);

        Random noiseRng = new Random(Objects.hash(plotId, type.ordinal(), epochSec));
        double noise = (noiseRng.nextDouble() - 0.5) * 2.0;
        boolean anomaly = noiseRng.nextDouble() < 0.02;

        return switch (type) {
            case SOIL_MOISTURE -> {
                // Evaporates ~3.2%/day if not irrigated, floor at 10%
                double dryLoss = Math.min(46.0, daysSinceWater * 3.2);
                double val = baseMoisture - dryLoss + 4.0 * waterCycle - 2.0 * diurnalCycle + 1.0 * noise + (anomaly ? -18.0 : 0.0);
                yield round(Math.max(10.0, Math.min(95.0, val)), 1);
            }
            case SOIL_PH -> {
                // Slow acidification ~0.04 pH/day without amendment
                double acidDrift = Math.min(1.6, daysSinceAmend * 0.04);
                double val = basePh - acidDrift + 0.12 * nutrientCycle + 0.04 * noise + (anomaly ? -0.9 : 0.0);
                yield round(Math.max(4.2, Math.min(8.8, val)), 2);
            }
            case SOIL_EC -> {
                // Salts concentrate slightly as soil dries, then drop if nutrients deplete
                double dryConcentration = Math.min(0.65, daysSinceWater * 0.045);
                double nutrientDrop = Math.min(0.55, daysSinceFert * 0.025);
                double val = baseEc + dryConcentration - nutrientDrop - 0.08 * waterCycle + 0.03 * noise + (anomaly ? 0.9 : 0.0);
                yield round(Math.max(0.15, val), 2);
            }
            case SOIL_N -> {
                double depletion = Math.min(85.0, daysSinceFert * 4.5);
                double val = baseN - depletion + 4.0 * nutrientCycle + 1.8 * noise + (anomaly ? 45.0 : 0.0);
                yield round(Math.max(15.0, val), 0);
            }
            case SOIL_P -> {
                double depletion = Math.min(30.0, daysSinceFert * 1.4);
                double val = baseP - depletion + 2.0 * nutrientCycle + 0.9 * noise + (anomaly ? 25.0 : 0.0);
                yield round(Math.max(8.0, val), 0);
            }
            case SOIL_K -> {
                double depletion = Math.min(95.0, daysSinceFert * 4.2);
                double val = baseK - depletion + 5.0 * nutrientCycle + 2.5 * noise + (anomaly ? 65.0 : 0.0);
                yield round(Math.max(35.0, val), 0);
            }
            case SOIL_TEMPERATURE -> {
                // Dry soil warms slightly faster during the day
                double dryWarming = Math.min(3.0, daysSinceWater * 0.2);
                double val = baseTemp + dryWarming + 4.2 * diurnalCycle + 0.4 * noise + (anomaly ? 9.0 : 0.0);
                yield round(val, 1);
            }
            case OTHER -> round(50.0 + 5.0 * noise, 2);
        };
    }

    private BigDecimal round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
