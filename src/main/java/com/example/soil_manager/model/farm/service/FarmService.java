package com.example.soil_manager.model.farm.service;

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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class FarmService {
    private final ISiteDao siteDao;
    private final IPlotDao plotDao;
    private final EntityManager entityManager;
    private final IUserDao userDao;

    public FarmService(ISiteDao siteDao, IPlotDao plotDao, EntityManager entityManager, IUserDao userDao) {
        this.siteDao = siteDao;
        this.plotDao = plotDao;
        this.entityManager = entityManager;
        this.userDao = userDao;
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
        return siteDao.findAllByOwner(getCurrentUser().getId()).stream().map(this::toResponse).toList();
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
        site.getPlots().clear();
        request.plots().forEach(plot -> site.getPlots().add(toPlot(plot, site)));
        return toResponse(siteDao.update(site));
    }

    public void deleteSite(UUID id) {
        requireSite(id);
        siteDao.deleteByPk(id);
    }

    @Transactional(readOnly = true)
    public List<PlotResponse> getPlots(UUID siteId) {
        requireSite(siteId);
        return plotDao.findBySiteId(siteId).stream().map(this::toResponse).toList();
    }

    public PlotResponse createPlot(UUID siteId, PlotRequest request) {
        Site site = requireSite(siteId);
        if (plotDao.findBySiteId(siteId).size() >= 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A site can have at most 20 plots");
        ensurePositionAvailable(siteId, request, null);
        return toResponse(plotDao.create(toPlot(request, site)));
    }

    public PlotResponse updatePlot(UUID plotId, PlotRequest request) {
        Plot plot = requirePlot(plotId);
        ensurePositionAvailable(plot.getSite().getSiteId(), request, plotId);
        applyPlot(plot, request);
        return toResponse(plotDao.update(plot));
    }

    public void deletePlot(UUID plotId) {
        requirePlot(plotId);
        plotDao.deleteByPk(plotId);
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
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        User user = userDao.getByEmail(authentication.getName().trim().toLowerCase(java.util.Locale.ROOT));
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        return user;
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
        List<PlotResponse> plots = entityManager.createQuery("SELECT p FROM Plot p WHERE p.site.siteId = :siteId ORDER BY p.name", Plot.class)
                .setParameter("siteId", site.getSiteId()).getResultList().stream().map(this::toResponse).toList();
        return new SiteResponse(site.getSiteId(), site.getName(), site.getAddress(), site.getAreaM2(), site.getPlantCount(), site.getStatus(), plots);
    }

    private PlotResponse toResponse(Plot plot) {
        List<SensorNode> devices = entityManager.createQuery(
                        "SELECT n FROM SensorNode n WHERE n.plot.plotId = :plotId", SensorNode.class)
                .setParameter("plotId", plot.getPlotId()).setMaxResults(1).getResultList();
        SensorNode device = devices.isEmpty() ? null : devices.get(0);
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
