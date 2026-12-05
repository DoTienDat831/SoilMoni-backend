package com.example.soil_manager.model.farm.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.model.farm.dao.IPlotDao;
import com.example.soil_manager.model.farm.dao.ISiteDao;
import com.example.soil_manager.model.farm.dto.*;
import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iam.enums.UserTypes;
import com.example.soil_manager.model.iot.SensorNode;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class FarmService {
    private final ISiteDao siteDao;
    private final IPlotDao plotDao;
    private final EntityManager entityManager;
    private final IUserDao userDao;
    private final CurrentUserProvider currentUserProvider;

    public FarmService(
            ISiteDao siteDao,
            IPlotDao plotDao,
            EntityManager entityManager,
            IUserDao userDao,
            CurrentUserProvider currentUserProvider
    ) {
        this.siteDao = siteDao;
        this.plotDao = plotDao;
        this.entityManager = entityManager;
        this.userDao = userDao;
        this.currentUserProvider = currentUserProvider;
    }

    public SiteResponse createSite(SiteRequest request) {
        User authenticatedUser = getCurrentUser();
        // Serialize garden creation per account so concurrent requests cannot exceed the plan limit.
        User owner = userDao.lockById(authenticatedUser.getId());
        if (owner == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        UserTypes plan = owner.getPlan() == null ? UserTypes.FREE : owner.getPlan();
        long currentGardenCount = siteDao.countByOwner(owner.getId());
        if (currentGardenCount >= plan.getGardenLimit()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Garden limit reached for " + plan.name() + " plan (" + plan.getGardenLimit() + ").");
        }

        validatePlotPositions(request.plots());
        Site site = Site.builder().name(request.name().trim()).address(request.address().trim())
                .areaM2(request.areaM2()).plantCount(request.plantCount()).status(request.status()).owner(owner).build();
        for (PlotRequest plotRequest : request.plots()) site.getPlots().add(toPlot(plotRequest, site));
        return toResponse(siteDao.save(site));
    }

    @Transactional(readOnly = true)
    public List<SiteResponse> getSites() {
        List<Site> sites = siteDao.findAllByOwner(getCurrentUser().getId());
        if (sites.isEmpty()) return List.of();
        List<UUID> siteIds = sites.stream().map(Site::getSiteId).toList();
        Map<UUID, List<PlotResponse>> plotsBySite = loadPlotsBySiteIds(siteIds);
        return sites.stream()
                .map(site -> toSiteResponse(site, plotsBySite.getOrDefault(site.getSiteId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SiteResponse getSite(UUID id) { return toResponse(requireSite(id)); }

    public SiteResponse updateSite(UUID id, SiteRequest request) {
        validatePlotPositions(request.plots());
        Site site = requireSite(id);
        site.setName(request.name().trim());
        site.setAddress(request.address().trim());
        site.setAreaM2(request.areaM2());
        site.setPlantCount(request.plantCount());
        site.setStatus(request.status());

        Map<UUID, Plot> existingById = site.getPlots().stream()
                .collect(Collectors.toMap(Plot::getPlotId, p -> p));

        Set<UUID> requestedIds = new HashSet<>();
        for (PlotRequest plotReq : request.plots()) {
            if (plotReq.plotId() != null) {
                if (!requestedIds.add(plotReq.plotId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate plotId in request");
                }
                if (!existingById.containsKey(plotReq.plotId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plot does not belong to this site");
                }
            }
        }

        List<UUID> removedIds = existingById.keySet().stream()
                .filter(existingId -> !requestedIds.contains(existingId))
                .toList();

        if (!removedIds.isEmpty()) {
            detachPlotReferences(removedIds);
            site.getPlots().removeIf(plot -> removedIds.contains(plot.getPlotId()));
            entityManager.flush();
        }

        // Move relocated plots to temporary negative row indices first so swapping two plots does not violate uk_plot_site_position.
        int tempRow = -1;
        boolean hasMovedPlots = false;
        for (PlotRequest plotReq : request.plots()) {
            if (plotReq.plotId() != null) {
                Plot existing = existingById.get(plotReq.plotId());
                boolean moved = !Objects.equals(existing.getRowIndex(), plotReq.rowIndex())
                        || !Objects.equals(existing.getColumnIndex(), plotReq.columnIndex());
                if (moved) {
                    existing.setRowIndex(tempRow--);
                    hasMovedPlots = true;
                }
            }
        }
        if (hasMovedPlots) {
            entityManager.flush();
        }

        for (PlotRequest plotReq : request.plots()) {
            if (plotReq.plotId() != null) {
                applyPlot(existingById.get(plotReq.plotId()), plotReq);
            } else {
                site.getPlots().add(toPlot(plotReq, site));
            }
        }

        entityManager.flush();
        return toResponse(site);
    }

    public void deleteSite(UUID id) {
        Site site = requireSite(id);
        List<UUID> plotIds = plotDao.findBySiteId(id).stream()
                .map(Plot::getPlotId)
                .toList();
        detachPlotReferences(plotIds);
        entityManager.createQuery("DELETE FROM DataAudit a WHERE a.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM DataIssue i WHERE i.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM QualityCheck c WHERE c.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM QualityRule r WHERE r.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM ReportRecord r WHERE r.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM KpiMetric k WHERE k.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM EconomicResult er WHERE er.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM TreatmentApplication a WHERE a.experiment.experimentId IN (SELECT e.experimentId FROM Experiment e WHERE e.site.siteId = :siteId)")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM GrowthStage g WHERE g.experiment.experimentId IN (SELECT e.experimentId FROM Experiment e WHERE e.site.siteId = :siteId)")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM Treatment t WHERE t.experiment.experimentId IN (SELECT e.experimentId FROM Experiment e WHERE e.site.siteId = :siteId)")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM Experiment e WHERE e.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM EnrichmentResult r WHERE r.enrichmentBatch.enrichmentId IN (SELECT eb.enrichmentId FROM EnrichmentBatch eb WHERE eb.site.siteId = :siteId)")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM EnrichmentBatch eb WHERE eb.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM BiocharBatch b WHERE b.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM FeedstockBatch f WHERE f.site.siteId = :siteId")
                .setParameter("siteId", id)
                .executeUpdate();
        siteDao.deleteByPk(site.getSiteId());
    }

    @Transactional(readOnly = true)
    public List<PlotResponse> getPlots(UUID siteId) {
        requireSite(siteId);
        return loadPlotsBySiteIds(List.of(siteId)).getOrDefault(siteId, List.of());
    }

    public PlotResponse createPlot(UUID siteId, PlotRequest request) {
        Site site = requireSite(siteId);
        if (plotDao.findBySiteId(siteId).size() >= 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A site can have at most 20 plots");
        ensurePositionAvailable(siteId, request, null);
        return toPlotResponse(plotDao.create(toPlot(request, site)), null);
    }

    public PlotResponse updatePlot(UUID plotId, PlotRequest request) {
        Plot plot = requirePlot(plotId);
        ensurePositionAvailable(plot.getSite().getSiteId(), request, plotId);
        applyPlot(plot, request);
        return toResponse(plotDao.update(plot));
    }

    public void deletePlot(UUID plotId) {
        requirePlot(plotId);
        detachPlotReferences(List.of(plotId));
        plotDao.deleteByPk(plotId);
    }

    private void detachPlotReferences(Collection<UUID> plotIds) {
        if (plotIds == null || plotIds.isEmpty()) return;
        entityManager.createQuery("UPDATE SensorNode n SET n.plot = null WHERE n.plot.plotId IN :plotIds")
                .setParameter("plotIds", plotIds)
                .executeUpdate();
        entityManager.createQuery("UPDATE SensorReading r SET r.plot = null WHERE r.plot.plotId IN :plotIds")
                .setParameter("plotIds", plotIds)
                .executeUpdate();
        entityManager.createQuery("UPDATE DataIssue i SET i.plot = null WHERE i.plot.plotId IN :plotIds")
                .setParameter("plotIds", plotIds)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM TreatmentApplication a WHERE a.plot.plotId IN :plotIds")
                .setParameter("plotIds", plotIds)
                .executeUpdate();
    }

    private Site requireSite(UUID id) {
        Site site = siteDao.get(id);
        if (site == null || site.getOwner() == null
                || !site.getOwner().getId().equals(getCurrentUser().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Site not found");
        }
        return site;
    }

    private User getCurrentUser() {
        return currentUserProvider.requireUser();
    }

    private Plot requirePlot(UUID id) {
        Plot plot = plotDao.get(id);
        if (plot == null || plot.getSite() == null || plot.getSite().getOwner() == null
                || !plot.getSite().getOwner().getId().equals(getCurrentUser().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Plot not found");
        }
        return plot;
    }

    private Plot toPlot(PlotRequest request, Site site) {
        Plot plot = Plot.builder().site(site).build();
        applyPlot(plot, request);
        return plot;
    }

    private void applyPlot(Plot plot, PlotRequest request) {
        plot.setName(request.name().trim());
        plot.setAreaM2(request.areaM2());
        plot.setRowIndex(request.rowIndex());
        plot.setColumnIndex(request.columnIndex());
        plot.setCropName(request.cropName() == null ? null : request.cropName().trim());
        plot.setSoilType(request.soilType() == null ? null : request.soilType().trim());
        plot.setStatus(request.status());
    }

    private SiteResponse toResponse(Site site) {
        List<PlotResponse> plots = loadPlotsBySiteIds(List.of(site.getSiteId()))
                .getOrDefault(site.getSiteId(), List.of());
        return toSiteResponse(site, plots);
    }

    private SiteResponse toSiteResponse(Site site, List<PlotResponse> plots) {
        return new SiteResponse(site.getSiteId(), site.getName(), site.getAddress(),
                site.getAreaM2(), site.getPlantCount(), site.getStatus(), plots);
    }

    private Map<UUID, List<PlotResponse>> loadPlotsBySiteIds(Collection<UUID> siteIds) {
        if (siteIds == null || siteIds.isEmpty()) return Map.of();

        List<Object[]> rows = entityManager.createQuery(
                        "SELECT p.site.siteId, p, n FROM Plot p "
                                + "LEFT JOIN SensorNode n ON n.plot = p "
                                + "WHERE p.site.siteId IN :siteIds "
                                + "ORDER BY p.name ASC",
                        Object[].class)
                .setParameter("siteIds", siteIds)
                .getResultList();

        Map<UUID, List<PlotResponse>> plotsBySite = new HashMap<>();
        for (Object[] row : rows) {
            UUID siteId = (UUID) row[0];
            Plot plot = (Plot) row[1];
            SensorNode device = (SensorNode) row[2];
            plotsBySite.computeIfAbsent(siteId, k -> new ArrayList<>())
                    .add(toPlotResponse(plot, device));
        }
        return plotsBySite;
    }

    private PlotResponse toResponse(Plot plot) {
        List<SensorNode> devices = entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE n.plot.plotId = :plotId", SensorNode.class)
                .setParameter("plotId", plot.getPlotId()).setMaxResults(1).getResultList();
        SensorNode device = devices.isEmpty() ? null : devices.get(0);
        return toPlotResponse(plot, device);
    }

    private PlotResponse toPlotResponse(Plot plot, SensorNode device) {
        return new PlotResponse(plot.getPlotId(), plot.getName(), plot.getAreaM2(), plot.getRowIndex(),
                plot.getColumnIndex(), plot.getCropName(), plot.getSoilType(), plot.getStatus(),
                device == null ? null : device.getNodeId(),
                device == null ? null : device.getDeviceCode(),
                device == null ? null : device.getName(),
                device == null ? null : device.getStatus());
    }

    private void validatePlotPositions(List<PlotRequest> plots) {
        Set<String> positions = new HashSet<>();
        for (PlotRequest plot : plots) {
            String key = plot.rowIndex() + ":" + plot.columnIndex();
            if (!positions.add(key)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plot positions must be unique within a site");
        }
    }

    private void ensurePositionAvailable(UUID siteId, PlotRequest request, UUID excludedPlotId) {
        boolean exists = plotDao.findBySiteId(siteId).stream().anyMatch(plot ->
                !Objects.equals(plot.getPlotId(), excludedPlotId)
                        && Objects.equals(plot.getRowIndex(), request.rowIndex())
                        && Objects.equals(plot.getColumnIndex(), request.columnIndex()));
        if (exists) throw new ResponseStatusException(HttpStatus.CONFLICT, "That grid position is already occupied");
    }
}
