package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class PlotDeviceService {
    private final EntityManager entityManager;
    private final IUserDao userDao;
    private final SensorProvisioningService provisioningService;
    private final SimulatedReadingGenerator readingGenerator;

    public PlotDeviceService(
            EntityManager entityManager,
            IUserDao userDao,
            SensorProvisioningService provisioningService,
            SimulatedReadingGenerator readingGenerator
    ) {
        this.entityManager = entityManager;
        this.userDao = userDao;
        this.provisioningService = provisioningService;
        this.readingGenerator = readingGenerator;
    }

    public IoTDeviceResponse assign(UUID plotId, UUID deviceId) {
        User owner = currentUser();
        Plot plot = findOwnedPlot(plotId, owner.getId());
        SensorNode device = findOwnedDevice(deviceId, owner.getId());
        if (device.getStatus() == IoTStatus.ERROR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A device in error state cannot be assigned");
        }

        if (device.getPlot() != null && !device.getPlot().getPlotId().equals(plotId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This device is already assigned to another plot");
        }

        SensorNode existingDevice = entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE n.plot.plotId = :plotId AND n.nodeId <> :deviceId",
                        SensorNode.class)
                .setParameter("plotId", plotId)
                .setParameter("deviceId", deviceId)
                .setMaxResults(1)
                .getResultStream().findFirst().orElse(null);
        if (existingDevice != null) {
            // Changing the dropdown selection replaces the device currently on this plot.
            existingDevice.unassignFromPlot();
            entityManager.flush();
        }

        try {
            device.assignToPlot(plot);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        provisioningService.ensureDefaultSensors(device);
        readingGenerator.backfillIfEmpty(device);
        return IoTDeviceResponse.from(device);
    }

    public IoTDeviceResponse unassign(UUID plotId, UUID deviceId) {
        User owner = currentUser();
        findOwnedPlot(plotId, owner.getId());
        SensorNode device = findOwnedDevice(deviceId, owner.getId());
        if (device.getPlot() == null) return IoTDeviceResponse.from(device);
        if (!device.getPlot().getPlotId().equals(plotId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This device is assigned to a different plot");
        }
        device.unassignFromPlot();
        return IoTDeviceResponse.from(device);
    }

    private Plot findOwnedPlot(UUID plotId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT p FROM Plot p WHERE p.plotId = :plotId AND p.site.owner.id = :ownerId", Plot.class)
                .setParameter("plotId", plotId)
                .setParameter("ownerId", ownerId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plot not found"));
    }

    private SensorNode findOwnedDevice(UUID deviceId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE n.nodeId = :deviceId AND n.owner.id = :ownerId", SensorNode.class)
                .setParameter("deviceId", deviceId)
                .setParameter("ownerId", ownerId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        User user = userDao.getByEmail(authentication.getName().trim().toLowerCase(Locale.ROOT));
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        return user;
    }
}
