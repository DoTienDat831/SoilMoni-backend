package com.example.soil_manager.model.dataquality.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.dataquality.dto.*;
import com.example.soil_manager.model.dataquality.entity.DataAudit;
import com.example.soil_manager.model.dataquality.entity.DataIssue;
import com.example.soil_manager.model.dataquality.entity.QualityCheck;
import com.example.soil_manager.model.dataquality.entity.QualityRule;
import com.example.soil_manager.model.dataquality.enums.*;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.entity.SensorReading;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import com.example.soil_manager.model.iot.enums.ReadingQuality;
import com.example.soil_manager.model.iot.enums.SensorType;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@Transactional
public class DataQualityService {

    private final EntityManager entityManager;
    private final CurrentUserProvider currentUserProvider;
    private final boolean scheduledEnabled;

    public DataQualityService(
            EntityManager entityManager,
            CurrentUserProvider currentUserProvider,
            @Value("${dataquality.enabled:true}") boolean scheduledEnabled
    ) {
        this.entityManager = entityManager;
        this.currentUserProvider = currentUserProvider;
        this.scheduledEnabled = scheduledEnabled;
    }

    // --- 1. Overview & Check Execution ---

    public DataQualityOverviewResponse getOverview(UUID siteId, int days) {
        Site site = requireOwnedSite(siteId, currentUserProvider.requireUserId());
        List<QualityRule> rules = ensureDefaultRules(site);

        int clampedDays = Math.max(1, Math.min(days, 90));
        Instant since = Instant.now().minus(Duration.ofDays(clampedDays));

        List<QualityCheck> checks = entityManager.createQuery(
                        "SELECT c FROM QualityCheck c WHERE c.site.siteId = :siteId AND c.checkedAt >= :since ORDER BY c.checkedAt ASC",
                        QualityCheck.class)
                .setParameter("siteId", siteId)
                .setParameter("since", since)
                .getResultList();

        QualityCheck latest = checks.isEmpty() ? runCheckForSite(site, "AUTO_INIT") : checks.get(checks.size() - 1);
        if (checks.isEmpty()) {
            checks = List.of(latest);
        }

        long openIssues = entityManager.createQuery(
                        "SELECT COUNT(i) FROM DataIssue i WHERE i.site.siteId = :siteId AND i.status = :status",
                        Long.class)
                .setParameter("siteId", siteId)
                .setParameter("status", IssueStatus.OPEN)
                .getSingleResult();

        int activeRules = (int) rules.stream().filter(QualityRule::isEnabled).count();
        return new DataQualityOverviewResponse(
                QualityCheckResponse.from(latest),
                openIssues,
                activeRules,
                rules.size(),
                checks.stream().map(QualityCheckResponse::from).toList()
        );
    }

    public QualityCheckResponse runManualCheck(UUID siteId) {
        User user = currentUserProvider.requireUser();
        Site site = requireOwnedSite(siteId, user.getId());
        QualityCheck check = runCheckForSite(site, "MANUAL:" + displayName(user));
        return QualityCheckResponse.from(check);
    }

    @Scheduled(fixedRateString = "${dataquality.check-interval-ms:60000}")
    public void runScheduledChecks() {
        if (!scheduledEnabled) return;
        List<Site> activeSites = entityManager.createQuery(
                        "SELECT DISTINCT n.plot.site FROM SensorNode n WHERE n.status = :status AND n.plot IS NOT NULL",
                        Site.class)
                .setParameter("status", IoTStatus.ACTIVE)
                .getResultList();
        for (Site site : activeSites) {
            runCheckForSite(site, "SCHEDULED");
        }
    }

    private QualityCheck runCheckForSite(Site site, String triggeredBy) {
        UUID siteId = site.getSiteId();
        List<QualityRule> rules = ensureDefaultRules(site);
        List<QualityRule> activeRules = rules.stream().filter(QualityRule::isEnabled).toList();

        Instant now = Instant.now();
        Instant periodFrom = now.minus(Duration.ofHours(24));

        List<SensorReading> readings = entityManager.createQuery(
                        "SELECT r FROM SensorReading r JOIN FETCH r.sensor s JOIN FETCH r.plot p "
                                + "WHERE p.site.siteId = :siteId AND r.measuredAt >= :since "
                                + "ORDER BY s.sensorId ASC, r.measuredAt ASC",
                        SensorReading.class)
                .setParameter("siteId", siteId)
                .setParameter("since", periodFrom)
                .getResultList();

        int total = readings.size();
        int flagged = 0;
        int rejected = 0;
        int outliers = 0;
        int duplicates = 0;
        int missing = 0;

        Map<UUID, SensorReading> prevBySensor = new HashMap<>();
        Set<String> seenSensorTime = new HashSet<>();

        for (SensorReading r : readings) {
            boolean readingFlagged = false;
            boolean readingRejected = false;
            SensorType type = r.getSensor().getSensorType();

            for (QualityRule rule : activeRules) {
                if (rule.getSensorType() != null && rule.getSensorType() != type) continue;

                if (rule.getRuleType() == QualityRuleType.RANGE) {
                    boolean outOfRule = (rule.getMinValue() != null && r.getValue().compareTo(rule.getMinValue()) < 0)
                            || (rule.getMaxValue() != null && r.getValue().compareTo(rule.getMaxValue()) > 0);
                    boolean isSuspect = r.getQuality() == ReadingQuality.SUSPECT || r.getQuality() == ReadingQuality.INVALID;
                    if (outOfRule || isSuspect) {
                        outliers++;
                        if (rule.getActionOnFail() == QualityAction.REJECT) readingRejected = true;
                        else readingFlagged = true;
                        recordIssueIfNew(site, rule, r, IssueType.OUTLIER, IssueSeverity.MEDIUM,
                                r.getValue() + " " + r.getSensor().getUnit(),
                                formatRange(rule.getMinValue(), rule.getMaxValue()),
                                r.getPlot().getName() + " · " + type.name() + " = " + r.getValue() + " " + r.getSensor().getUnit());
                    }
                } else if (rule.getRuleType() == QualityRuleType.DUPLICATE) {
                    String key = r.getSensor().getSensorId() + ":" + r.getMeasuredAt().getEpochSecond();
                    if (!seenSensorTime.add(key)) {
                        duplicates++;
                        readingFlagged = true;
                        recordIssueIfNew(site, rule, r, IssueType.DUPLICATE, IssueSeverity.LOW,
                                r.getMeasuredAt().toString(), "Unique timestamp",
                                "Duplicate reading on " + r.getPlot().getName() + " · " + type.name());
                    }
                } else if ((rule.getRuleType() == QualityRuleType.RATE_OF_CHANGE || rule.getRuleType() == QualityRuleType.DRIFT)
                        && rule.getMaxDelta() != null) {
                    SensorReading prev = prevBySensor.get(r.getSensor().getSensorId());
                    if (prev != null) {
                        BigDecimal delta = r.getValue().subtract(prev.getValue()).abs();
                        if (delta.compareTo(rule.getMaxDelta()) > 0) {
                            readingFlagged = true;
                            recordIssueIfNew(site, rule, r, IssueType.DRIFT, IssueSeverity.HIGH,
                                    "Δ " + delta + " " + r.getSensor().getUnit(),
                                    "≤ " + rule.getMaxDelta(),
                                    r.getPlot().getName() + " · " + type.name() + " changed by " + delta);
                        }
                    }
                }
            }

            if (readingRejected) rejected++;
            else if (readingFlagged) flagged++;
            prevBySensor.put(r.getSensor().getSensorId(), r);
        }

        // Check missing gaps for active nodes
        Optional<QualityRule> gapRule = activeRules.stream()
                .filter(r -> r.getRuleType() == QualityRuleType.MISSING_GAP)
                .findFirst();
        if (gapRule.isPresent()) {
            int windowMin = gapRule.get().getWindowMinutes() == null ? 15 : gapRule.get().getWindowMinutes();
            Instant cutoff = now.minus(Duration.ofMinutes(windowMin));
            List<SensorNode> staleNodes = entityManager.createQuery(
                            "SELECT n FROM SensorNode n JOIN FETCH n.plot p "
                                    + "WHERE p.site.siteId = :siteId AND n.status = :status "
                                    + "AND (n.lastSeenAt IS NULL OR n.lastSeenAt < :cutoff)",
                            SensorNode.class)
                    .setParameter("siteId", siteId)
                    .setParameter("status", IoTStatus.ACTIVE)
                    .setParameter("cutoff", cutoff)
                    .getResultList();
            missing = staleNodes.size();
            for (SensorNode node : staleNodes) {
                recordAudit(site, AuditActorType.QC_ENGINE, "QC Engine", "Data gap detected",
                        node.getDeviceCode() + " · " + node.getPlot().getName() + " silent > " + windowMin + "m",
                        "Open", null, null, node.getNodeId().toString());
            }
        }

        int passed = Math.max(0, total - flagged - rejected);
        QualityCheck finalCheck = new QualityCheck(
                site, periodFrom, now, total, passed, flagged, rejected, missing, duplicates, outliers, activeRules.size(), triggeredBy
        );
        entityManager.persist(finalCheck);
        entityManager.flush();
        recordAudit(
                site,
                AuditActorType.QC_ENGINE,
                "QC Engine",
                "Batch validation complete",
                total + " readings · " + finalCheck.getValidPct() + "% valid",
                finalCheck.getValidPct().compareTo(new BigDecimal("95.0")) >= 0 ? "Passed" : "Flagged",
                null,
                null,
                finalCheck.getCheckId().toString()
        );
        entityManager.flush();
        return finalCheck;
    }

    private void recordIssueIfNew(
            Site site,
            QualityRule rule,
            SensorReading reading,
            IssueType issueType,
            IssueSeverity severity,
            String observed,
            String expected,
            String summary
    ) {
        Long exists = entityManager.createQuery(
                        "SELECT COUNT(i) FROM DataIssue i WHERE i.readingId = :rid AND i.rule.ruleId = :ruleId",
                        Long.class)
                .setParameter("rid", reading.getReadingId())
                .setParameter("ruleId", rule.getRuleId())
                .getSingleResult();
        if (exists > 0) return;

        DataIssue issue = new DataIssue(
                site, null, rule, reading.getPlot(), reading.getSensor(),
                reading.getReadingId(), issueType, severity, observed, expected, summary
        );
        entityManager.persist(issue);
        recordAudit(
                site,
                AuditActorType.QC_ENGINE,
                "QC Engine",
                issueType == IssueType.DRIFT ? "Drift detected" : "Outlier flagged",
                summary,
                "Flagged",
                null,
                observed,
                String.valueOf(reading.getReadingId())
        );
    }

    // --- 2. Quality Rules ---

    public List<QualityRuleResponse> getRules(UUID siteId) {
        Site site = requireOwnedSite(siteId, currentUserProvider.requireUserId());
        return ensureDefaultRules(site).stream().map(QualityRuleResponse::from).toList();
    }

    public QualityRuleResponse createRule(UUID siteId, CreateQualityRuleRequest request) {
        User user = currentUserProvider.requireUser();
        Site site = requireOwnedSite(siteId, user.getId());
        List<QualityRule> existing = ensureDefaultRules(site);
        String code = String.format(Locale.ROOT, "QC-%03d", existing.size() + 1);

        QualityRule rule = new QualityRule(
                site,
                code,
                request.name(),
                request.description(),
                request.ruleType(),
                request.sensorType(),
                request.minValue(),
                request.maxValue(),
                request.maxDelta(),
                request.windowMinutes(),
                request.actionOnFail(),
                request.enabled() == null || request.enabled()
        );
        entityManager.persist(rule);
        recordAudit(site, AuditActorType.USER, displayName(user), "QC rule created",
                rule.getRuleCode() + " · " + rule.getName(), "Applied", null, rule.isEnabled() ? "Active" : "Paused",
                rule.getRuleId() == null ? rule.getRuleCode() : rule.getRuleId().toString());
        entityManager.flush();
        return QualityRuleResponse.from(rule);
    }

    public QualityRuleResponse updateRule(UUID ruleId, UpdateQualityRuleRequest request) {
        User user = currentUserProvider.requireUser();
        QualityRule rule = requireOwnedRule(ruleId, user.getId());
        String beforeState = (rule.isEnabled() ? "Active" : "Paused")
                + (rule.getMaxDelta() != null ? " · delta " + rule.getMaxDelta() : "");

        rule.update(
                request.name(),
                request.description(),
                request.minValue(),
                request.maxValue(),
                request.maxDelta(),
                request.windowMinutes(),
                request.actionOnFail(),
                request.enabled()
        );

        String afterState = (rule.isEnabled() ? "Active" : "Paused")
                + (rule.getMaxDelta() != null ? " · delta " + rule.getMaxDelta() : "");

        recordAudit(rule.getSite(), AuditActorType.USER, displayName(user), "QC rule updated",
                rule.getRuleCode() + " · " + rule.getName(), "Applied", beforeState, afterState, rule.getRuleId().toString());
        entityManager.flush();
        return QualityRuleResponse.from(rule);
    }

    public void deleteRule(UUID ruleId) {
        User user = currentUserProvider.requireUser();
        QualityRule rule = requireOwnedRule(ruleId, user.getId());
        entityManager.createQuery("UPDATE DataIssue i SET i.rule = null WHERE i.rule.ruleId = :id")
                .setParameter("id", ruleId)
                .executeUpdate();
        recordAudit(rule.getSite(), AuditActorType.USER, displayName(user), "QC rule deleted",
                rule.getRuleCode() + " · " + rule.getName(), "Logged", "Active", "Deleted", rule.getRuleId().toString());
        entityManager.remove(rule);
    }

    // --- 3. Data Issues ---

    @Transactional(readOnly = true)
    public List<DataIssueResponse> getIssues(UUID siteId, IssueStatus status) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        String jpql = status == null
                ? "SELECT i FROM DataIssue i LEFT JOIN FETCH i.rule LEFT JOIN FETCH i.plot WHERE i.site.siteId = :siteId ORDER BY i.detectedAt DESC"
                : "SELECT i FROM DataIssue i LEFT JOIN FETCH i.rule LEFT JOIN FETCH i.plot WHERE i.site.siteId = :siteId AND i.status = :status ORDER BY i.detectedAt DESC";
        var q = entityManager.createQuery(jpql, DataIssue.class).setParameter("siteId", siteId).setMaxResults(100);
        if (status != null) q.setParameter("status", status);
        return q.getResultList().stream().map(DataIssueResponse::from).toList();
    }

    public DataIssueResponse resolveIssue(UUID issueId, ResolveDataIssueRequest request) {
        User user = currentUserProvider.requireUser();
        DataIssue issue = requireOwnedIssue(issueId, user.getId());
        String before = issue.getStatus().name();
        issue.updateResolution(request.status(), user, request.resolutionNote());
        recordAudit(
                issue.getSite(),
                AuditActorType.USER,
                displayName(user),
                "Issue " + request.status().name().toLowerCase(Locale.ROOT),
                issue.getSummary(),
                request.status() == IssueStatus.OPEN ? "Open" : "Resolved",
                before,
                request.status().name(),
                issue.getIssueId().toString()
        );
        entityManager.flush();
        return DataIssueResponse.from(issue);
    }

    // --- 4. Audit Trail & Export ---

    @Transactional(readOnly = true)
    public List<DataAuditResponse> getAuditLogs(UUID siteId, String query, String filter) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        List<DataAudit> rows = entityManager.createQuery(
                        "SELECT a FROM DataAudit a WHERE a.site.siteId = :siteId ORDER BY a.occurredAt DESC",
                        DataAudit.class)
                .setParameter("siteId", siteId)
                .setMaxResults(200)
                .getResultList();

        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return rows.stream()
                .filter(a -> {
                    if (!q.isEmpty()) {
                        String blob = (a.getActorName() + " " + a.getAction() + " " + a.getTargetSummary()).toLowerCase(Locale.ROOT);
                        if (!blob.contains(q)) return false;
                    }
                    if ("Issues only".equalsIgnoreCase(filter)) {
                        return "Flagged".equalsIgnoreCase(a.getResultLabel()) || "Open".equalsIgnoreCase(a.getResultLabel());
                    }
                    if ("QC engine".equalsIgnoreCase(filter)) {
                        return a.getActorType() == AuditActorType.QC_ENGINE;
                    }
                    return true;
                })
                .map(DataAuditResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportAuditCsv(UUID siteId) {
        List<DataAuditResponse> logs = getAuditLogs(siteId, null, null);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Timestamp,Actor Type,Actor,Action,Target,Result,Before,After\n");
        for (DataAuditResponse a : logs) {
            sb.append(csv(a.occurredAt().toString())).append(',')
                    .append(csv(a.actorType().name())).append(',')
                    .append(csv(a.actorName())).append(',')
                    .append(csv(a.action())).append(',')
                    .append(csv(a.targetSummary())).append(',')
                    .append(csv(a.resultLabel())).append(',')
                    .append(csv(a.beforeValue())).append(',')
                    .append(csv(a.afterValue())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    // --- Helpers ---

    private List<QualityRule> ensureDefaultRules(Site site) {
        List<QualityRule> existing = entityManager.createQuery(
                        "SELECT r FROM QualityRule r WHERE r.site.siteId = :siteId ORDER BY r.ruleCode ASC",
                        QualityRule.class)
                .setParameter("siteId", site.getSiteId())
                .getResultList();
        if (!existing.isEmpty()) return existing;

        List<QualityRule> defaults = List.of(
                new QualityRule(site, "QC-001", "Valid sensor range",
                        "Flag or reject readings outside configured sensor operating limits.",
                        QualityRuleType.RANGE, null, null, null, null, null, QualityAction.FLAG, true),
                new QualityRule(site, "QC-002", "Duplicate timestamp check",
                        "Flag repeated sensor and timestamp combinations.",
                        QualityRuleType.DUPLICATE, null, null, null, null, null, QualityAction.FLAG, true),
                new QualityRule(site, "QC-003", "Moisture rate-of-change",
                        "Flag soil moisture jumps above 15% between consecutive readings.",
                        QualityRuleType.RATE_OF_CHANGE, SensorType.SOIL_MOISTURE, null, null, new BigDecimal("15.0"), 5, QualityAction.FLAG, true),
                new QualityRule(site, "QC-004", "pH drift detection",
                        "Flag pH changes above 0.8 between consecutive readings.",
                        QualityRuleType.DRIFT, SensorType.SOIL_PH, null, null, new BigDecimal("0.80"), null, QualityAction.FLAG, false)
        );
        for (QualityRule rule : defaults) {
            entityManager.persist(rule);
        }
        entityManager.flush();
        return defaults;
    }

    private void recordAudit(
            Site site,
            AuditActorType actorType,
            String actorName,
            String action,
            String target,
            String result,
            String before,
            String after,
            String refId
    ) {
        entityManager.persist(new DataAudit(site, actorType, actorName, action, target, result, before, after, refId));
    }

    private String formatRange(BigDecimal min, BigDecimal max) {
        if (min == null && max == null) return "Sensor operating limits";
        return (min == null ? "−∞" : min.toPlainString()) + " – " + (max == null ? "+∞" : max.toPlainString());
    }

    private String displayName(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) return user.getFullName().trim();
        return user.getUsername();
    }

    private String csv(String v) {
        if (v == null) return "";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private Site requireOwnedSite(UUID siteId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT s FROM Site s WHERE s.siteId = :siteId AND s.owner.id = :ownerId", Site.class)
                .setParameter("siteId", siteId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Site not found"));
    }

    private QualityRule requireOwnedRule(UUID ruleId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT r FROM QualityRule r JOIN FETCH r.site WHERE r.ruleId = :id AND r.site.owner.id = :ownerId",
                        QualityRule.class)
                .setParameter("id", ruleId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Quality rule not found"));
    }

    private DataIssue requireOwnedIssue(UUID issueId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT i FROM DataIssue i JOIN FETCH i.site WHERE i.issueId = :id AND i.site.owner.id = :ownerId",
                        DataIssue.class)
                .setParameter("id", issueId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Data issue not found"));
    }
}
