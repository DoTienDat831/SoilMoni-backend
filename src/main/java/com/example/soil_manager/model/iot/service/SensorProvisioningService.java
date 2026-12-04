package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.model.iot.Sensor;
import com.example.soil_manager.model.iot.SensorConfig;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class SensorProvisioningService {

    private record SensorSpec(
            SensorType type,
            String channelCode,
            String name,
            String unit,
            int samplingIntervalSeconds,
            BigDecimal minValue,
            BigDecimal maxValue
    ) {}

    private static final List<SensorSpec> DEFAULT_SENSORS = List.of(
            new SensorSpec(SensorType.SOIL_PH, "ch-ph", "Soil pH", "pH", 10, new BigDecimal("5.50"), new BigDecimal("7.50")),
            new SensorSpec(SensorType.SOIL_MOISTURE, "ch-moisture", "Soil Moisture", "%", 10, new BigDecimal("25.0"), new BigDecimal("80.0")),
            new SensorSpec(SensorType.SOIL_EC, "ch-ec", "Electrical Conductivity", "mS/cm", 10, new BigDecimal("0.40"), new BigDecimal("2.20")),
            new SensorSpec(SensorType.SOIL_N, "ch-n", "Nitrogen (N)", "mg/kg", 10, new BigDecimal("50"), new BigDecimal("180")),
            new SensorSpec(SensorType.SOIL_P, "ch-p", "Phosphorus (P)", "mg/kg", 10, new BigDecimal("20"), new BigDecimal("80")),
            new SensorSpec(SensorType.SOIL_K, "ch-k", "Potassium (K)", "mg/kg", 10, new BigDecimal("80"), new BigDecimal("250")),
            new SensorSpec(SensorType.SOIL_TEMPERATURE, "ch-temp", "Soil Temperature", "°C", 10, new BigDecimal("12.0"), new BigDecimal("35.0"))
    );

    private final EntityManager entityManager;

    public SensorProvisioningService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Idempotently ensures a node has all 7 default soil sensors and their initial v1 configs. */
    public List<Sensor> ensureDefaultSensors(SensorNode node) {
        List<Sensor> existing = entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.node.nodeId = :nodeId", Sensor.class)
                .setParameter("nodeId", node.getNodeId())
                .getResultList();

        Set<String> existingChannels = existing.stream()
                .map(Sensor::getChannelCode)
                .collect(Collectors.toSet());

        Instant effectiveFrom = Instant.now().minus(Duration.ofDays(365));
        boolean createdAny = false;
        for (SensorSpec spec : DEFAULT_SENSORS) {
            if (existingChannels.contains(spec.channelCode())) continue;

            Sensor sensor = new Sensor(node, spec.type(), spec.channelCode(), spec.name(), spec.unit());
            entityManager.persist(sensor);

            SensorConfig config = new SensorConfig(
                    sensor,
                    1,
                    spec.samplingIntervalSeconds(),
                    BigDecimal.ZERO,
                    BigDecimal.ONE,
                    spec.minValue(),
                    spec.maxValue(),
                    effectiveFrom
            );
            entityManager.persist(config);
            existing.add(sensor);
            createdAny = true;
        }

        if (createdAny) {
            entityManager.flush();
        }
        return existing;
    }
}
