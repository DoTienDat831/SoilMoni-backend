package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.exception.UnauthorizedException;
import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.dto.PlotLatestReadingsResponse;
import com.example.soil_manager.model.iot.dto.PlotReadingHistoryResponse;
import com.example.soil_manager.model.iot.dto.ReadingPointResponse;
import com.example.soil_manager.model.iot.dto.SensorValueResponse;
import com.example.soil_manager.model.iot.entity.SensorReading;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.persistence.EntityManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class SoilReadingService {

    private static final int MAX_HISTORY_HOURS = 720;
    private static final int MAX_HISTORY_LIMIT = 500;

    private final EntityManager entityManager;
    private final IUserDao userDao;

    public SoilReadingService(EntityManager entityManager, IUserDao userDao) {
        this.entityManager = entityManager;
        this.userDao = userDao;
    }

    public List<PlotLatestReadingsResponse> getLatestForSite(UUID siteId) {
        User owner = currentUser();
        requireOwnedSite(siteId, owner.getId());

        List<Plot> plots = entityManager.createQuery(
                        "SELECT p FROM Plot p WHERE p.site.siteId = :siteId ORDER BY p.name", Plot.class)
                .setParameter("siteId", siteId)
                .getResultList();
        if (plots.isEmpty()) return List.of();

        return buildLatestResponses(plots);
    }

    public PlotLatestReadingsResponse getLatestForPlot(UUID plotId) {
        User owner = currentUser();
        Plot plot = requireOwnedPlot(plotId, owner.getId());
        return buildLatestResponses(List.of(plot)).get(0);
    }

    public PlotReadingHistoryResponse getPlotHistory(UUID plotId, SensorType sensorType, int hours, int limit) {
        User owner = currentUser();
        requireOwnedPlot(plotId, owner.getId());

        int clampedHours = Math.max(1, Math.min(hours, MAX_HISTORY_HOURS));
        int clampedLimit = Math.max(1, Math.min(limit, MAX_HISTORY_LIMIT));
        Instant since = Instant.now().minus(Duration.ofHours(clampedHours));

        List<SensorReading> rows = entityManager.createQuery(
                        "SELECT r FROM SensorReading r JOIN FETCH r.sensor s "
                                + "WHERE r.plot.plotId = :plotId "
                                + "AND s.sensorType = :sensorType "
                                + "AND r.measuredAt >= :since "
                                + "ORDER BY r.measuredAt DESC",
                        SensorReading.class)
                .setParameter("plotId", plotId)
                .setParameter("sensorType", sensorType)
                .setParameter("since", since)
                .setMaxResults(clampedLimit)
                .getResultList();

        String unit = rows.isEmpty() ? null : rows.get(0).getSensor().getUnit();
        List<ReadingPointResponse> points = new ArrayList<>(rows.size());
        for (SensorReading r : rows) {
            points.add(new ReadingPointResponse(
                    r.getMeasuredAt(),
                    r.getValue(),
                    r.getQuality(),
                    r.getDataSource()
            ));
        }
        Collections.reverse(points);
        return new PlotReadingHistoryResponse(plotId, sensorType, unit, points);
    }

    private List<PlotLatestReadingsResponse> buildLatestResponses(List<Plot> plots) {
        List<UUID> plotIds = plots.stream().map(Plot::getPlotId).toList();

        List<SensorNode> nodes = entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE n.plot.plotId IN :plotIds", SensorNode.class)
                .setParameter("plotIds", plotIds)
                .getResultList();

        Map<UUID, SensorNode> deviceByPlot = new HashMap<>();
        List<UUID> activePlotIds = new ArrayList<>();
        for (SensorNode node : nodes) {
            UUID pid = node.getPlot().getPlotId();
            deviceByPlot.put(pid, node);
            if (node.getStatus() == IoTStatus.ACTIVE) {
                activePlotIds.add(pid);
            }
        }

        Map<UUID, Map<SensorType, SensorValueResponse>> readingsByPlot = new HashMap<>();
        if (!activePlotIds.isEmpty()) {
            List<SensorReading> latestRows = entityManager.createQuery(
                            "SELECT r FROM SensorReading r JOIN FETCH r.sensor s "
                                    + "WHERE r.plot.plotId IN :plotIds "
                                    + "AND r.measuredAt = ("
                                    + "  SELECT MAX(r2.measuredAt) FROM SensorReading r2 "
                                    + "  WHERE r2.plot.plotId = r.plot.plotId "
                                    + "    AND r2.sensor.sensorId = r.sensor.sensorId"
                                    + ")",
                            SensorReading.class)
                    .setParameter("plotIds", activePlotIds)
                    .getResultList();

            for (SensorReading r : latestRows) {
                UUID pid = r.getPlot().getPlotId();
                SensorType type = r.getSensor().getSensorType();
                Map<SensorType, SensorValueResponse> map =
                        readingsByPlot.computeIfAbsent(pid, k -> new EnumMap<>(SensorType.class));
                map.putIfAbsent(type, new SensorValueResponse(
                        type,
                        r.getValue(),
                        r.getSensor().getUnit(),
                        r.getQuality(),
                        r.getDataSource(),
                        r.getMeasuredAt()
                ));
            }
        }

        List<PlotLatestReadingsResponse> result = new ArrayList<>(plots.size());
        for (Plot plot : plots) {
            SensorNode device = deviceByPlot.get(plot.getPlotId());
            Map<SensorType, SensorValueResponse> readings =
                    readingsByPlot.getOrDefault(plot.getPlotId(), Map.of());
            Instant lastMeasuredAt = readings.values().stream()
                    .map(SensorValueResponse::measuredAt)
                    .max(Instant::compareTo)
                    .orElse(null);

            result.add(new PlotLatestReadingsResponse(
                    plot.getPlotId(),
                    plot.getName(),
                    device == null ? null : device.getNodeId(),
                    device == null ? null : device.getDeviceCode(),
                    device == null ? null : device.getStatus(),
                    lastMeasuredAt,
                    readings
            ));
        }
        return result;
    }

    private Site requireOwnedSite(UUID siteId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT s FROM Site s WHERE s.siteId = :siteId AND s.owner.id = :ownerId", Site.class)
                .setParameter("siteId", siteId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Site not found"));
    }

    private Plot requireOwnedPlot(UUID plotId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT p FROM Plot p WHERE p.plotId = :plotId AND p.site.owner.id = :ownerId", Plot.class)
                .setParameter("plotId", plotId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Plot not found"));
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Authentication required");
        }
        User user = userDao.getByEmail(authentication.getName().trim().toLowerCase(Locale.ROOT));
        if (user == null) throw new UnauthorizedException("User not found");
        return user;
    }
}
