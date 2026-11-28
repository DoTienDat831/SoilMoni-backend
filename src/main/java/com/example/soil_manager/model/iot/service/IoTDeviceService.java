package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class IoTDeviceService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final EntityManager entityManager;
    private final IUserDao userDao;

    public IoTDeviceService(EntityManager entityManager, IUserDao userDao) {
        this.entityManager = entityManager;
        this.userDao = userDao;
    }

    public IoTDeviceResponse purchaseSoilSense() {
        User owner = currentUser();
        String deviceCode = "SM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        String pin = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        SensorNode device = new SensorNode(deviceCode, "SoilSense IoT", "SoilSense IoT", null, pin, owner);
        entityManager.persist(device);
        return IoTDeviceResponse.from(device);
    }

    @Transactional(readOnly = true)
    public List<IoTDeviceResponse> getMyDevices() {
        User owner = currentUser();
        return entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE n.owner.id = :ownerId ORDER BY n.createdAt DESC",
                        SensorNode.class)
                .setParameter("ownerId", owner.getId())
                .getResultList().stream().map(IoTDeviceResponse::from).toList();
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
