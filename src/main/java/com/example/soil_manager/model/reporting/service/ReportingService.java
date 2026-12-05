package com.example.soil_manager.model.reporting.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.biochar.entity.BiocharBatch;
import com.example.soil_manager.model.biochar.entity.FeedstockBatch;
import com.example.soil_manager.model.experiment.entity.Experiment;
import com.example.soil_manager.model.experiment.entity.Treatment;
import com.example.soil_manager.model.experiment.entity.TreatmentApplication;
import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iot.SensorNode;
import com.example.soil_manager.model.iot.entity.SensorReading;
import com.example.soil_manager.model.iot.enums.IoTStatus;
import com.example.soil_manager.model.iot.enums.ReadingQuality;
import com.example.soil_manager.model.iot.enums.SensorType;
import com.example.soil_manager.model.reporting.dto.*;
import com.example.soil_manager.model.reporting.entity.EconomicResult;
import com.example.soil_manager.model.reporting.entity.KpiMetric;
import com.example.soil_manager.model.reporting.entity.ReportRecord;
import com.example.soil_manager.model.reporting.enums.ReportCategory;
import com.example.soil_manager.model.reporting.enums.ReportFormat;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional
public class ReportingService {

    public record DownloadedReport(String filename, String contentType, byte[] content) {}

    private static final BigDecimal CO2E_FACTOR = new BigDecimal("3.67");
    private static final BigDecimal DEFAULT_CARBON_PCT = new BigDecimal("68.0");
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final EntityManager entityManager;
    private final CurrentUserProvider currentUserProvider;

    public ReportingService(EntityManager entityManager, CurrentUserProvider currentUserProvider) {
        this.entityManager = entityManager;
        this.currentUserProvider = currentUserProvider;
    }

    // --- 1. Economic Results ---

    @Transactional(readOnly = true)
    public List<EconomicResultResponse> getEconomicResults(UUID experimentId) {
        requireOwnedExperiment(experimentId, currentUserProvider.requireUserId());
        return entityManager.createQuery(
                        "SELECT r FROM EconomicResult r LEFT JOIN FETCH r.treatment "
                                + "WHERE r.experiment.experimentId = :expId ORDER BY r.updatedAt DESC",
                        EconomicResult.class)
                .setParameter("expId", experimentId)
                .getResultList().stream().map(EconomicResultResponse::from).toList();
    }

    public EconomicResultResponse upsertEconomicResult(UUID experimentId, UpsertEconomicResultRequest request) {
        Experiment experiment = requireOwnedExperiment(experimentId, currentUserProvider.requireUserId());
        Treatment treatment = null;
        if (request.treatmentId() != null) {
            treatment = entityManager.createQuery(
                            "SELECT t FROM Treatment t WHERE t.treatmentId = :tid AND t.experiment.experimentId = :expId",
                            Treatment.class)
                    .setParameter("tid", request.treatmentId())
                    .setParameter("expId", experimentId)
                    .getResultStream().findFirst()
                    .orElseThrow(() -> new NotFoundException("Treatment not found in this experiment"));
        }

        EconomicResult existing;
        if (treatment == null) {
            existing = entityManager.createQuery(
                            "SELECT r FROM EconomicResult r WHERE r.experiment.experimentId = :expId AND r.treatment IS NULL",
                            EconomicResult.class)
                    .setParameter("expId", experimentId)
                    .getResultStream().findFirst().orElse(null);
        } else {
            existing = entityManager.createQuery(
                            "SELECT r FROM EconomicResult r WHERE r.experiment.experimentId = :expId AND r.treatment.treatmentId = :tid",
                            EconomicResult.class)
                    .setParameter("expId", experimentId)
                    .setParameter("tid", treatment.getTreatmentId())
                    .getResultStream().findFirst().orElse(null);
        }

        if (existing != null) {
            existing.updateValues(
                    request.cropYieldTHa(),
                    request.inputCostPerHa(),
                    request.biocharCostPerTon(),
                    request.revenuePerHa(),
                    request.currency(),
                    request.notes()
            );
            entityManager.flush();
            return EconomicResultResponse.from(existing);
        }

        EconomicResult created = new EconomicResult(
                experiment.getSite(),
                experiment,
                treatment,
                request.cropYieldTHa(),
                request.inputCostPerHa(),
                request.biocharCostPerTon(),
                request.revenuePerHa(),
                request.currency(),
                request.notes()
        );
        entityManager.persist(created);
        entityManager.flush();
        return EconomicResultResponse.from(created);
    }

    // --- 2. Reporting Summary (Technical / Economic / Environmental KPIs) ---

    @Transactional(readOnly = true)
    public ReportingSummaryResponse getSummary(UUID siteId, UUID experimentId, UUID treatmentId) {
        Long ownerId = currentUserProvider.requireUserId();
        Site site = requireOwnedSite(siteId, ownerId);
        Experiment experiment = experimentId == null ? null : requireOwnedExperimentInSite(experimentId, siteId);
        Treatment treatment = (experiment != null && treatmentId != null)
                ? requireTreatmentInExperiment(treatmentId, experimentId)
                : null;
        return computeSummary(site, experiment, treatment);
    }

    // --- 3. Reports Library & Generation ---

    @Transactional(readOnly = true)
    public List<ReportResponse> getReports(UUID siteId, ReportCategory category) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        String jpql = category == null
                ? "SELECT r FROM ReportRecord r WHERE r.site.siteId = :siteId ORDER BY r.createdAt DESC"
                : "SELECT r FROM ReportRecord r WHERE r.site.siteId = :siteId AND r.category = :category ORDER BY r.createdAt DESC";
        var query = entityManager.createQuery(jpql, ReportRecord.class).setParameter("siteId", siteId);
        if (category != null) query.setParameter("category", category);
        return query.getResultList().stream().map(ReportResponse::from).toList();
    }

    public ReportResponse generateReport(UUID siteId, GenerateReportRequest request) {
        User user = currentUserProvider.requireUser();
        Site site = requireOwnedSite(siteId, user.getId());
        Experiment experiment = request.experimentId() == null
                ? null
                : requireOwnedExperimentInSite(request.experimentId(), siteId);
        Treatment treatment = (experiment != null && request.treatmentId() != null)
                ? requireTreatmentInExperiment(request.treatmentId(), experiment.getExperimentId())
                : null;

        ReportingSummaryResponse summary = computeSummary(site, experiment, treatment);

        // Persist computed KPI snapshots into reporting.kpis
        List<KpiItemResponse> allKpis = new ArrayList<>();
        allKpis.addAll(summary.technical());
        allKpis.addAll(summary.economic());
        allKpis.addAll(summary.environmental());
        for (KpiItemResponse item : allKpis) {
            entityManager.persist(new KpiMetric(
                    site,
                    experiment,
                    treatment,
                    item.category(),
                    item.kpiCode(),
                    item.label(),
                    item.metricValue(),
                    item.displayValue(),
                    item.unit(),
                    item.deltaText()
            ));
        }

        String title = (request.title() != null && !request.title().isBlank())
                ? request.title().trim()
                : defaultTitle(request.category(), summary.cropSeason());

        String payload = buildExportContent(title, request.category(), request.format(), summary);
        long sizeBytes = payload.getBytes(StandardCharsets.UTF_8).length;

        ReportRecord record = new ReportRecord(
                site,
                experiment,
                treatment,
                user,
                title,
                request.category(),
                summary.cropSeason(),
                summary.modelLabel(),
                request.format(),
                payload,
                sizeBytes
        );
        entityManager.persist(record);
        entityManager.flush();
        return ReportResponse.from(record);
    }

    @Transactional(readOnly = true)
    public DownloadedReport downloadReport(UUID reportId) {
        ReportRecord record = requireOwnedReport(reportId, currentUserProvider.requireUserId());
        String slug = record.getCategory().name().toLowerCase(Locale.ROOT)
                + "-" + FILE_DATE.format(record.getCreatedAt());
        if (record.getFormat() == ReportFormat.EXCEL) {
            byte[] bytes = ("\uFEFF" + record.getPayloadJson()).getBytes(StandardCharsets.UTF_8);
            return new DownloadedReport(slug + ".csv", "text/csv; charset=UTF-8", bytes);
        }
        byte[] bytes = record.getPayloadJson().getBytes(StandardCharsets.UTF_8);
        return new DownloadedReport(slug + ".html", "text/html; charset=UTF-8", bytes);
    }

    public void deleteReport(UUID reportId) {
        ReportRecord record = requireOwnedReport(reportId, currentUserProvider.requireUserId());
        entityManager.remove(record);
    }

    // --- Core KPI Aggregation ---

    private ReportingSummaryResponse computeSummary(Site site, Experiment experiment, Treatment treatment) {
        UUID siteId = site.getSiteId();
        List<UUID> targetPlotIds = resolveTargetPlotIds(siteId, experiment, treatment);

        int activeSensorPlots = 0;
        if (!targetPlotIds.isEmpty()) {
            Long activeNodes = entityManager.createQuery(
                            "SELECT COUNT(n) FROM SensorNode n WHERE n.plot.plotId IN :ids AND n.status = :status",
                            Long.class)
                    .setParameter("ids", targetPlotIds)
                    .setParameter("status", IoTStatus.ACTIVE)
                    .getSingleResult();
            activeSensorPlots = activeNodes.intValue();
        }

        // Latest readings for target plots
        Map<SensorType, List<BigDecimal>> valuesByType = new EnumMap<>(SensorType.class);
        long totalReadings = 0;
        long validReadings = 0;
        if (!targetPlotIds.isEmpty()) {
            List<SensorReading> latestRows = entityManager.createQuery(
                            "SELECT r FROM SensorReading r JOIN FETCH r.sensor s "
                                    + "WHERE r.plot.plotId IN :ids "
                                    + "AND r.measuredAt = ("
                                    + "  SELECT MAX(r2.measuredAt) FROM SensorReading r2 "
                                    + "  WHERE r2.plot.plotId = r.plot.plotId AND r2.sensor.sensorId = r.sensor.sensorId"
                                    + ")",
                            SensorReading.class)
                    .setParameter("ids", targetPlotIds)
                    .getResultList();

            for (SensorReading r : latestRows) {
                totalReadings++;
                if (r.getQuality() == ReadingQuality.VALID) validReadings++;
                valuesByType.computeIfAbsent(r.getSensor().getSensorType(), k -> new ArrayList<>())
                        .add(r.getValue());
            }
        }

        BigDecimal avgPh = average(valuesByType.get(SensorType.SOIL_PH), 2);
        BigDecimal avgMoisture = average(valuesByType.get(SensorType.SOIL_MOISTURE), 1);
        BigDecimal meanSqi = computeMeanSqi(valuesByType, totalReadings, validReadings);

        // Economic results
        List<EconomicResult> econList = experiment == null
                ? List.of()
                : entityManager.createQuery(
                        "SELECT r FROM EconomicResult r LEFT JOIN FETCH r.treatment WHERE r.experiment.experimentId = :expId",
                        EconomicResult.class)
                .setParameter("expId", experiment.getExperimentId())
                .getResultList();

        EconomicResult selectedEcon = pickEconomicResult(econList, treatment);
        EconomicResult controlEcon = econList.stream()
                .filter(e -> e.getTreatment() != null && e.getTreatment().isControl())
                .findFirst().orElse(null);

        BigDecimal yieldVal = selectedEcon == null ? null : selectedEcon.getCropYieldTHa();
        BigDecimal costVal = selectedEcon == null ? null : selectedEcon.getInputCostPerHa();
        BigDecimal biocharCostVal = selectedEcon == null ? null : selectedEcon.getBiocharCostPerTon();
        BigDecimal netReturnVal = selectedEcon == null ? null : selectedEcon.getNetReturnPerHa();
        String currency = selectedEcon == null ? "USD" : selectedEcon.getCurrency();
        String currencySymbol = "VND".equalsIgnoreCase(currency) ? "₫" : "$";

        // Environmental metrics from biochar.*
        List<FeedstockBatch> feedstocks = entityManager.createQuery(
                        "SELECT f FROM FeedstockBatch f WHERE f.site.siteId = :siteId", FeedstockBatch.class)
                .setParameter("siteId", siteId)
                .getResultList();
        BigDecimal residueKg = feedstocks.stream()
                .map(FeedstockBatch::getCollectedKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<BiocharBatch> biochars = entityManager.createQuery(
                        "SELECT b FROM BiocharBatch b WHERE b.site.siteId = :siteId", BiocharBatch.class)
                .setParameter("siteId", siteId)
                .getResultList();
        BigDecimal carbonTonnesCo2e = BigDecimal.ZERO;
        for (BiocharBatch b : biochars) {
            if (b.getOutputKg() == null) continue;
            BigDecimal cPct = b.getRawCarbonPct() == null ? DEFAULT_CARBON_PCT : b.getRawCarbonPct();
            BigDecimal kgCo2e = b.getOutputKg()
                    .multiply(cPct)
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
                    .multiply(CO2E_FACTOR);
            carbonTonnesCo2e = carbonTonnesCo2e.add(kgCo2e.divide(BigDecimal.valueOf(1000), 4, RoundingMode.HALF_UP));
        }
        carbonTonnesCo2e = carbonTonnesCo2e.setScale(2, RoundingMode.HALF_UP);

        String validPctText = totalReadings > 0
                ? Math.round((validReadings * 100.0) / totalReadings) + "% valid readings"
                : "No live sensor data";

        List<KpiItemResponse> technical = List.of(
                new KpiItemResponse("MEAN_SQI", ReportCategory.TECHNICAL, "Mean SQI",
                        meanSqi, meanSqi != null ? meanSqi.intValue() + " / 100" : "—", "/100", validPctText),
                new KpiItemResponse("SOIL_PH", ReportCategory.TECHNICAL, "Soil pH",
                        avgPh, avgPh != null ? avgPh.toPlainString() : "—", "pH",
                        avgPh != null && avgPh.compareTo(new BigDecimal("5.8")) >= 0 && avgPh.compareTo(new BigDecimal("7.0")) <= 0
                                ? "Within target range" : (avgPh == null ? "Awaiting readings" : "Outside 5.8–7.0")),
                new KpiItemResponse("CROP_YIELD", ReportCategory.TECHNICAL, "Crop yield",
                        yieldVal, yieldVal != null ? yieldVal + " t/ha" : "—", "t/ha",
                        formatPercentDelta(yieldVal, controlEcon == null ? null : controlEcon.getCropYieldTHa(), "vs. control"))
        );

        List<KpiItemResponse> economic = List.of(
                new KpiItemResponse("COST_PER_HA", ReportCategory.ECONOMIC, "Cost per hectare",
                        costVal, costVal != null ? currencySymbol + costVal.setScale(0, RoundingMode.HALF_UP) : "—", currency + "/ha",
                        formatPercentDelta(costVal, controlEcon == null ? null : controlEcon.getInputCostPerHa(), "vs. control")),
                new KpiItemResponse("BIOCHAR_COST", ReportCategory.ECONOMIC, "Biochar production",
                        biocharCostVal, biocharCostVal != null ? currencySymbol + biocharCostVal.setScale(0, RoundingMode.HALF_UP) + " / t" : "—", currency + "/t",
                        biochars.size() + " pyrolysis batches"),
                new KpiItemResponse("NET_RETURN", ReportCategory.ECONOMIC, "Estimated net return",
                        netReturnVal, netReturnVal != null ? currencySymbol + netReturnVal.setScale(0, RoundingMode.HALF_UP) + " / ha" : "—", currency + "/ha",
                        formatPercentDelta(netReturnVal, controlEcon == null ? null : controlEcon.getNetReturnPerHa(), "vs. control"))
        );

        List<KpiItemResponse> environmental = List.of(
                new KpiItemResponse("CARBON_STORED", ReportCategory.ENVIRONMENTAL, "Carbon stored",
                        carbonTonnesCo2e, carbonTonnesCo2e + " t CO₂e", "t CO₂e",
                        biochars.size() + " biochar batches"),
                new KpiItemResponse("RESIDUE_REUSED", ReportCategory.ENVIRONMENTAL, "Residue reused",
                        residueKg, residueKg.setScale(0, RoundingMode.HALF_UP) + " kg", "kg",
                        feedstocks.size() + " feedstock lots"),
                new KpiItemResponse("SOIL_MOISTURE_AVG", ReportCategory.ENVIRONMENTAL, "Mean soil moisture",
                        avgMoisture, avgMoisture != null ? avgMoisture + "%" : "—", "%",
                        activeSensorPlots + " active sensor plots")
        );

        String seasonLabel = experiment == null ? "All seasons" : experiment.getCropSeason();
        String modelLabel = treatment == null ? "All models" : (treatment.getCode() + " · " + treatment.getName());

        return new ReportingSummaryResponse(
                siteId,
                site.getName(),
                experiment == null ? null : experiment.getExperimentId(),
                seasonLabel,
                treatment == null ? null : treatment.getTreatmentId(),
                modelLabel,
                targetPlotIds.size(),
                activeSensorPlots,
                Instant.now(),
                technical,
                economic,
                environmental
        );
    }

    private List<UUID> resolveTargetPlotIds(UUID siteId, Experiment experiment, Treatment treatment) {
        if (experiment != null) {
            String jpql = treatment == null
                    ? "SELECT a.plot.plotId FROM TreatmentApplication a WHERE a.experiment.experimentId = :expId"
                    : "SELECT a.plot.plotId FROM TreatmentApplication a WHERE a.experiment.experimentId = :expId AND a.treatment.treatmentId = :tid";
            var q = entityManager.createQuery(jpql, UUID.class)
                    .setParameter("expId", experiment.getExperimentId());
            if (treatment != null) q.setParameter("tid", treatment.getTreatmentId());
            List<UUID> expPlots = q.getResultList();
            if (!expPlots.isEmpty() || treatment != null) return expPlots;
        }
        return entityManager.createQuery("SELECT p.plotId FROM Plot p WHERE p.site.siteId = :siteId", UUID.class)
                .setParameter("siteId", siteId)
                .getResultList();
    }

    private EconomicResult pickEconomicResult(List<EconomicResult> list, Treatment treatment) {
        if (list.isEmpty()) return null;
        if (treatment != null) {
            return list.stream()
                    .filter(e -> e.getTreatment() != null && e.getTreatment().getTreatmentId().equals(treatment.getTreatmentId()))
                    .findFirst().orElse(null);
        }
        return list.stream()
                .filter(e -> e.getTreatment() == null)
                .findFirst()
                .orElse(list.get(0));
    }

    private BigDecimal computeMeanSqi(Map<SensorType, List<BigDecimal>> byType, long total, long valid) {
        if (total == 0) return null;
        double validRatio = (double) valid / total;
        BigDecimal avgPh = average(byType.get(SensorType.SOIL_PH), 2);
        BigDecimal avgMoist = average(byType.get(SensorType.SOIL_MOISTURE), 1);
        double score = 68.0 + validRatio * 20.0;
        if (avgPh != null && avgPh.doubleValue() >= 5.8 && avgPh.doubleValue() <= 7.0) score += 6.0;
        if (avgMoist != null && avgMoist.doubleValue() >= 40.0 && avgMoist.doubleValue() <= 70.0) score += 4.0;
        return BigDecimal.valueOf(Math.min(100, Math.round(score)));
    }

    private BigDecimal average(List<BigDecimal> values, int scale) {
        if (values == null || values.isEmpty()) return null;
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), scale, RoundingMode.HALF_UP);
    }

    private String formatPercentDelta(BigDecimal current, BigDecimal baseline, String suffix) {
        if (current == null || baseline == null || baseline.compareTo(BigDecimal.ZERO) == 0) {
            return current == null ? "Not recorded" : "Recorded";
        }
        if (current.compareTo(baseline) == 0) return "Baseline";
        BigDecimal pct = current.subtract(baseline)
                .multiply(BigDecimal.valueOf(100))
                .divide(baseline.abs(), 1, RoundingMode.HALF_UP);
        return (pct.compareTo(BigDecimal.ZERO) >= 0 ? "+" : "") + pct + "% " + suffix;
    }

    private String defaultTitle(ReportCategory category, String season) {
        return switch (category) {
            case TECHNICAL -> "Technical soil & crop performance · " + season;
            case ECONOMIC -> "Economic & biochar cost assessment · " + season;
            case ENVIRONMENTAL -> "Environmental & carbon impact brief · " + season;
            case FULL_SEASON -> "Full season summary report · " + season;
        };
    }

    private String buildExportContent(
            String title,
            ReportCategory category,
            ReportFormat format,
            ReportingSummaryResponse summary
    ) {
        List<KpiItemResponse> rows = new ArrayList<>();
        if (category == ReportCategory.FULL_SEASON || category == ReportCategory.TECHNICAL) rows.addAll(summary.technical());
        if (category == ReportCategory.FULL_SEASON || category == ReportCategory.ECONOMIC) rows.addAll(summary.economic());
        if (category == ReportCategory.FULL_SEASON || category == ReportCategory.ENVIRONMENTAL) rows.addAll(summary.environmental());

        if (format == ReportFormat.EXCEL) {
            StringBuilder csv = new StringBuilder();
            csv.append("Report Title,Garden,Season,Model,Plots,Active Sensor Plots\n");
            csv.append(csvCell(title)).append(',')
                    .append(csvCell(summary.siteName())).append(',')
                    .append(csvCell(summary.cropSeason())).append(',')
                    .append(csvCell(summary.modelLabel())).append(',')
                    .append(summary.plotCount()).append(',')
                    .append(summary.activeSensorPlots()).append("\n\n");
            csv.append("Category,KPI Code,Indicator,Value,Unit,Note / Delta\n");
            for (KpiItemResponse kpi : rows) {
                csv.append(csvCell(kpi.category().name())).append(',')
                        .append(csvCell(kpi.kpiCode())).append(',')
                        .append(csvCell(kpi.label())).append(',')
                        .append(csvCell(kpi.displayValue())).append(',')
                        .append(csvCell(kpi.unit())).append(',')
                        .append(csvCell(kpi.deltaText())).append('\n');
            }
            return csv.toString();
        }

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
                .append("<title>").append(escapeHtml(title)).append("</title>")
                .append("<style>body{font-family:system-ui,-apple-system,sans-serif;max-width:820px;margin:32px auto;color:#243d31;line-height:1.5}")
                .append("h1{margin:0 0 6px;font-size:24px}p.meta{color:#66786e;margin:0 0 24px;font-size:14px}")
                .append("table{width:100%;border-collapse:collapse;margin-top:12px}th,td{padding:10px 12px;border-bottom:1px solid #e1e9e2;text-align:left;font-size:14px}")
                .append("th{background:#f3f7f4;color:#3d5b49;font-weight:650}@media print{button{display:none}}</style></head><body>")
                .append("<h1>").append(escapeHtml(title)).append("</h1>")
                .append("<p class=\"meta\">Garden: <strong>").append(escapeHtml(summary.siteName()))
                .append("</strong> · Season: <strong>").append(escapeHtml(summary.cropSeason()))
                .append("</strong> · Model: <strong>").append(escapeHtml(summary.modelLabel()))
                .append("</strong> · Plots: ").append(summary.plotCount())
                .append(" (").append(summary.activeSensorPlots()).append(" active sensors)</p>")
                .append("<table><thead><tr><th>Category</th><th>Indicator</th><th>Value</th><th>Note / Delta</th></tr></thead><tbody>");
        for (KpiItemResponse kpi : rows) {
            html.append("<tr><td>").append(escapeHtml(kpi.category().name()))
                    .append("</td><td>").append(escapeHtml(kpi.label()))
                    .append("</td><td><strong>").append(escapeHtml(kpi.displayValue()))
                    .append("</strong></td><td>").append(escapeHtml(kpi.deltaText()))
                    .append("</td></tr>");
        }
        html.append("</tbody></table></body></html>");
        return html.toString();
    }

    private String csvCell(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private Site requireOwnedSite(UUID siteId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT s FROM Site s WHERE s.siteId = :siteId AND s.owner.id = :ownerId", Site.class)
                .setParameter("siteId", siteId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Site not found"));
    }

    private Experiment requireOwnedExperiment(UUID experimentId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT e FROM Experiment e JOIN FETCH e.site WHERE e.experimentId = :id AND e.site.owner.id = :ownerId",
                        Experiment.class)
                .setParameter("id", experimentId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Experiment not found"));
    }

    private Experiment requireOwnedExperimentInSite(UUID experimentId, UUID siteId) {
        return entityManager.createQuery(
                        "SELECT e FROM Experiment e WHERE e.experimentId = :id AND e.site.siteId = :siteId",
                        Experiment.class)
                .setParameter("id", experimentId)
                .setParameter("siteId", siteId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Experiment not found in this site"));
    }

    private Treatment requireTreatmentInExperiment(UUID treatmentId, UUID experimentId) {
        return entityManager.createQuery(
                        "SELECT t FROM Treatment t WHERE t.treatmentId = :tid AND t.experiment.experimentId = :expId",
                        Treatment.class)
                .setParameter("tid", treatmentId)
                .setParameter("expId", experimentId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Treatment not found in this experiment"));
    }

    private ReportRecord requireOwnedReport(UUID reportId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT r FROM ReportRecord r WHERE r.reportId = :id AND r.site.owner.id = :ownerId",
                        ReportRecord.class)
                .setParameter("id", reportId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Report not found"));
    }
}
