package com.example.soil_manager.model.iot.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.exception.BusinessRuleException;
import com.example.soil_manager.exception.ConflictException;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iam.enums.UserTypes;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.dto.ConnectDeviceRequest;
import com.example.soil_manager.model.iot.dto.IoTDeviceResponse;
import com.example.soil_manager.model.iot.dto.PurchasedDeviceResponse;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class IoTDeviceService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final EntityManager entityManager;
    private final IUserDao userDao;
    private final CurrentUserProvider currentUserProvider;
    private final PasswordEncoder passwordEncoder;
    private final SensorProvisioningService provisioningService;
    private final SimulatedReadingGenerator readingGenerator;

    public IoTDeviceService(
            EntityManager entityManager,
            IUserDao userDao,
            CurrentUserProvider currentUserProvider,
            PasswordEncoder passwordEncoder,
            SensorProvisioningService provisioningService,
            SimulatedReadingGenerator readingGenerator
    ) {
        this.entityManager = entityManager;
        this.userDao = userDao;
        this.currentUserProvider = currentUserProvider;
        this.passwordEncoder = passwordEncoder;
        this.provisioningService = provisioningService;
        this.readingGenerator = readingGenerator;
    }

    public PurchasedDeviceResponse purchaseSoilSense() {
        User authenticated = currentUser();
        // Serialize device creation per account so concurrent purchases cannot exceed the plan limit.
        User owner = userDao.lockById(authenticated.getId());
        if (owner == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");

        UserTypes plan = owner.getPlan() == null ? UserTypes.FREE : owner.getPlan();
        Long currentDeviceCount = entityManager.createQuery(
                        "SELECT COUNT(n) FROM SensorNode n WHERE n.owner.id = :ownerId", Long.class)
                .setParameter("ownerId", owner.getId())
                .getSingleResult();
        if (currentDeviceCount >= plan.getDeviceLimit()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Device limit reached for " + plan.name() + " plan (" + plan.getDeviceLimit() + ").");
        }

        String deviceCode = generateUniqueDeviceCode();
        String rawPin = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        String pinHash = passwordEncoder.encode(rawPin);
        SensorNode device = new SensorNode(deviceCode, "SoilSense IoT", "SoilSense IoT", pinHash, owner);
        entityManager.persist(device);
        entityManager.flush();
        provisioningService.ensureDefaultSensors(device);
        return PurchasedDeviceResponse.from(device, rawPin);
    }

    private String generateUniqueDeviceCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = "SM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
            Long exists = entityManager.createQuery(
                            "SELECT COUNT(n) FROM SensorNode n WHERE UPPER(n.deviceCode) = :code", Long.class)
                    .setParameter("code", candidate)
                    .getSingleResult();
            if (exists == 0) return candidate;
        }
        throw new ConflictException("Could not generate a unique device code, please retry");
    }

    public IoTDeviceResponse connectDevice(ConnectDeviceRequest request) {
        User owner = currentUser();
        String normalizedCode = request.deviceCode().trim().toUpperCase(Locale.ROOT);
        SensorNode device = entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE UPPER(n.deviceCode) = :deviceCode",
                        SensorNode.class)
                .setParameter("deviceCode", normalizedCode)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Device not found"));

        boolean ownedByCurrentUser = device.getOwner() != null
                && Objects.equals(device.getOwner().getId(), owner.getId());
        if (device.getOwner() != null && !ownedByCurrentUser) {
            throw new ConflictException("This device belongs to another workspace");
        }
        if (device.getStatus() == IoTStatus.ERROR) {
            throw new ConflictException("A device in error state cannot be connected");
        }

        String rawPin = request.pin() == null ? null : request.pin().trim();
        if (rawPin != null && !rawPin.isBlank()) {
            if (device.getCredentialHash() != null && !passwordEncoder.matches(rawPin, device.getCredentialHash())) {
                throw new BusinessRuleException("Invalid device PIN");
            }
        } else if (!ownedByCurrentUser && device.getCredentialHash() != null) {
            throw new BusinessRuleException("Device PIN is required to claim this device");
        }

        device.connectToWorkspace(owner);
        provisioningService.ensureDefaultSensors(device);
        readingGenerator.backfillIfEmpty(device);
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
        return currentUserProvider.requireUser();
    }
}
