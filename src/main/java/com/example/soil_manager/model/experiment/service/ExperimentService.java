package com.example.soil_manager.model.experiment.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.exception.BusinessRuleException;
import com.example.soil_manager.exception.ConflictException;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.experiment.dto.AssignTreatmentApplicationRequest;
import com.example.soil_manager.model.experiment.dto.ExperimentDetailResponse;
import com.example.soil_manager.model.experiment.dto.ExperimentRequest;
import com.example.soil_manager.model.experiment.dto.GrowthStageRequest;
import com.example.soil_manager.model.experiment.dto.GrowthStageResponse;
import com.example.soil_manager.model.experiment.dto.TreatmentApplicationResponse;
import com.example.soil_manager.model.experiment.dto.TreatmentRequest;
import com.example.soil_manager.model.experiment.dto.TreatmentResponse;
import com.example.soil_manager.model.biochar.entity.EnrichmentBatch;
import com.example.soil_manager.model.experiment.entity.Experiment;
import com.example.soil_manager.model.experiment.entity.GrowthStage;
import com.example.soil_manager.model.experiment.entity.Treatment;
import com.example.soil_manager.model.experiment.entity.TreatmentApplication;
import com.example.soil_manager.model.farm.entity.Plot;
import com.example.soil_manager.model.farm.entity.Site;
import com.example.soil_manager.model.iam.entity.User;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ExperimentService {

    private final EntityManager entityManager;
    private final CurrentUserProvider currentUserProvider;

    public ExperimentService(EntityManager entityManager, CurrentUserProvider currentUserProvider) {
        this.entityManager = entityManager;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional(readOnly = true)
    public List<ExperimentDetailResponse> getExperiments(UUID siteId) {
        requireOwnedSite(siteId, currentUser().getId());
        List<Experiment> experiments = entityManager.createQuery(
                        "SELECT e FROM Experiment e WHERE e.site.siteId = :siteId ORDER BY e.createdAt DESC",
                        Experiment.class)
                .setParameter("siteId", siteId)
                .getResultList();
        return experiments.stream().map(this::toDetailResponse).toList();
    }

    @Transactional(readOnly = true)
    public ExperimentDetailResponse getExperiment(UUID experimentId) {
        Experiment experiment = requireOwnedExperiment(experimentId, currentUser().getId());
        return toDetailResponse(experiment);
    }

    public ExperimentDetailResponse createExperiment(UUID siteId, ExperimentRequest request) {
        Site site = requireOwnedSite(siteId, currentUser().getId());
        Experiment experiment = new Experiment(
                site,
                request.name(),
                request.cropSeason(),
                request.cropName(),
                request.startDate(),
                request.endDate(),
                request.status(),
                request.notes()
        );
        entityManager.persist(experiment);
        entityManager.flush();
        return toDetailResponse(experiment);
    }

    public ExperimentDetailResponse updateExperiment(UUID experimentId, ExperimentRequest request) {
        Experiment experiment = requireOwnedExperiment(experimentId, currentUser().getId());
        experiment.update(
                request.name(),
                request.cropSeason(),
                request.cropName(),
                request.startDate(),
                request.endDate(),
                request.status(),
                request.notes()
        );
        entityManager.flush();
        return toDetailResponse(experiment);
    }

    public void deleteExperiment(UUID experimentId) {
        Experiment experiment = requireOwnedExperiment(experimentId, currentUser().getId());
        entityManager.createQuery("UPDATE ReportRecord r SET r.experiment = null, r.treatment = null WHERE r.experiment.experimentId = :id")
                .setParameter("id", experimentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM KpiMetric k WHERE k.experiment.experimentId = :id")
                .setParameter("id", experimentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM EconomicResult er WHERE er.experiment.experimentId = :id")
                .setParameter("id", experimentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM TreatmentApplication a WHERE a.experiment.experimentId = :id")
                .setParameter("id", experimentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM GrowthStage g WHERE g.experiment.experimentId = :id")
                .setParameter("id", experimentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM Treatment t WHERE t.experiment.experimentId = :id")
                .setParameter("id", experimentId)
                .executeUpdate();
        entityManager.remove(experiment);
    }

    public TreatmentResponse createTreatment(UUID experimentId, TreatmentRequest request) {
        Experiment experiment = requireOwnedExperiment(experimentId, currentUser().getId());
        if (request.control()) {
            ensureNoOtherControl(experimentId, null);
        }
        Treatment treatment = new Treatment(
                experiment,
                request.code(),
                request.name(),
                request.control(),
                request.amendmentType(),
                request.biocharDoseValue(),
                request.biocharDoseUnit(),
                request.formulaNotes()
        );
        entityManager.persist(treatment);
        entityManager.flush();
        return TreatmentResponse.from(treatment);
    }

    public TreatmentResponse updateTreatment(UUID treatmentId, TreatmentRequest request) {
        Treatment treatment = requireOwnedTreatment(treatmentId, currentUser().getId());
        if (request.control()) {
            ensureNoOtherControl(treatment.getExperiment().getExperimentId(), treatmentId);
        }
        treatment.update(
                request.code(),
                request.name(),
                request.control(),
                request.amendmentType(),
                request.biocharDoseValue(),
                request.biocharDoseUnit(),
                request.formulaNotes()
        );
        entityManager.flush();
        return TreatmentResponse.from(treatment);
    }

    public void deleteTreatment(UUID treatmentId) {
        Treatment treatment = requireOwnedTreatment(treatmentId, currentUser().getId());
        entityManager.createQuery("UPDATE ReportRecord r SET r.treatment = null WHERE r.treatment.treatmentId = :id")
                .setParameter("id", treatmentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM KpiMetric k WHERE k.treatment.treatmentId = :id")
                .setParameter("id", treatmentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM EconomicResult er WHERE er.treatment.treatmentId = :id")
                .setParameter("id", treatmentId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM TreatmentApplication a WHERE a.treatment.treatmentId = :id")
                .setParameter("id", treatmentId)
                .executeUpdate();
        entityManager.remove(treatment);
    }

    public TreatmentApplicationResponse assignApplication(
            UUID experimentId,
            AssignTreatmentApplicationRequest request
    ) {
        Long ownerId = currentUser().getId();
        Experiment experiment = requireOwnedExperiment(experimentId, ownerId);
        UUID siteId = experiment.getSite().getSiteId();

        Treatment treatment = entityManager.createQuery(
                        "SELECT t FROM Treatment t WHERE t.treatmentId = :treatmentId AND t.experiment.experimentId = :experimentId",
                        Treatment.class)
                .setParameter("treatmentId", request.treatmentId())
                .setParameter("experimentId", experimentId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Treatment not found in this experiment"));

        Plot plot = entityManager.createQuery(
                        "SELECT p FROM Plot p WHERE p.plotId = :plotId AND p.site.siteId = :siteId",
                        Plot.class)
                .setParameter("plotId", request.plotId())
                .setParameter("siteId", siteId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Plot not found in this site"));

        EnrichmentBatch batch = null;
        if (request.enrichmentBatchId() != null) {
            batch = entityManager.createQuery(
                            "SELECT b FROM EnrichmentBatch b WHERE b.enrichmentId = :batchId AND b.site.siteId = :siteId",
                            EnrichmentBatch.class)
                    .setParameter("batchId", request.enrichmentBatchId())
                    .setParameter("siteId", siteId)
                    .getResultStream().findFirst()
                    .orElseThrow(() -> new NotFoundException("Enrichment batch not found in this site"));
            if (!batch.isReleased()) {
                throw new BusinessRuleException("Only RELEASED enrichment batches can be applied to a plot");
            }
        }

        TreatmentApplication existing = entityManager.createQuery(
                        "SELECT a FROM TreatmentApplication a WHERE a.experiment.experimentId = :experimentId AND a.plot.plotId = :plotId",
                        TreatmentApplication.class)
                .setParameter("experimentId", experimentId)
                .setParameter("plotId", request.plotId())
                .getResultStream().findFirst()
                .orElse(null);

        if (existing != null) {
            existing.reassign(
                    treatment,
                    batch,
                    request.appliedAt(),
                    request.actualDoseValue(),
                    request.doseUnit(),
                    request.notes()
            );
            entityManager.flush();
            return TreatmentApplicationResponse.from(existing);
        }

        TreatmentApplication application = new TreatmentApplication(
                experiment,
                treatment,
                plot,
                batch,
                request.appliedAt(),
                request.actualDoseValue(),
                request.doseUnit(),
                request.notes()
        );
        entityManager.persist(application);
        entityManager.flush();
        return TreatmentApplicationResponse.from(application);
    }

    public void removeApplication(UUID experimentId, UUID plotId) {
        requireOwnedExperiment(experimentId, currentUser().getId());
        entityManager.createQuery(
                        "DELETE FROM TreatmentApplication a WHERE a.experiment.experimentId = :experimentId AND a.plot.plotId = :plotId")
                .setParameter("experimentId", experimentId)
                .setParameter("plotId", plotId)
                .executeUpdate();
    }

    public GrowthStageResponse createGrowthStage(UUID experimentId, GrowthStageRequest request) {
        Experiment experiment = requireOwnedExperiment(experimentId, currentUser().getId());
        GrowthStage stage = new GrowthStage(
                experiment,
                request.stageName(),
                request.stageOrder(),
                request.startedAt(),
                request.endedAt(),
                request.notes()
        );
        entityManager.persist(stage);
        entityManager.flush();
        return GrowthStageResponse.from(stage);
    }

    public GrowthStageResponse updateGrowthStage(UUID stageId, GrowthStageRequest request) {
        GrowthStage stage = requireOwnedGrowthStage(stageId, currentUser().getId());
        stage.update(
                request.stageName(),
                request.stageOrder(),
                request.startedAt(),
                request.endedAt(),
                request.notes()
        );
        entityManager.flush();
        return GrowthStageResponse.from(stage);
    }

    public void deleteGrowthStage(UUID stageId) {
        GrowthStage stage = requireOwnedGrowthStage(stageId, currentUser().getId());
        entityManager.remove(stage);
    }

    private void ensureNoOtherControl(UUID experimentId, UUID excludedTreatmentId) {
        String jpql = excludedTreatmentId == null
                ? "SELECT COUNT(t) FROM Treatment t WHERE t.experiment.experimentId = :experimentId AND t.control = true"
                : "SELECT COUNT(t) FROM Treatment t WHERE t.experiment.experimentId = :experimentId AND t.control = true AND t.treatmentId <> :excludedId";
        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("experimentId", experimentId);
        if (excludedTreatmentId != null) {
            query.setParameter("excludedId", excludedTreatmentId);
        }
        if (query.getSingleResult() > 0) {
            throw new ConflictException("An experiment can only have one control treatment");
        }
    }

    private ExperimentDetailResponse toDetailResponse(Experiment experiment) {
        UUID experimentId = experiment.getExperimentId();
        List<TreatmentResponse> treatments = entityManager.createQuery(
                        "SELECT t FROM Treatment t WHERE t.experiment.experimentId = :id ORDER BY t.control DESC, t.code ASC",
                        Treatment.class)
                .setParameter("id", experimentId)
                .getResultList().stream().map(TreatmentResponse::from).toList();

        List<TreatmentApplicationResponse> applications = entityManager.createQuery(
                        "SELECT a FROM TreatmentApplication a "
                                + "JOIN FETCH a.treatment "
                                + "JOIN FETCH a.plot "
                                + "LEFT JOIN FETCH a.enrichmentBatch "
                                + "WHERE a.experiment.experimentId = :id ORDER BY a.plot.name ASC",
                        TreatmentApplication.class)
                .setParameter("id", experimentId)
                .getResultList().stream().map(TreatmentApplicationResponse::from).toList();

        List<GrowthStageResponse> stages = entityManager.createQuery(
                        "SELECT g FROM GrowthStage g WHERE g.experiment.experimentId = :id ORDER BY g.stageOrder ASC, g.startedAt ASC",
                        GrowthStage.class)
                .setParameter("id", experimentId)
                .getResultList().stream().map(GrowthStageResponse::from).toList();

        return ExperimentDetailResponse.from(experiment, treatments, applications, stages);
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
                        "SELECT e FROM Experiment e WHERE e.experimentId = :experimentId AND e.site.owner.id = :ownerId",
                        Experiment.class)
                .setParameter("experimentId", experimentId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Experiment not found"));
    }

    private Treatment requireOwnedTreatment(UUID treatmentId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT t FROM Treatment t WHERE t.treatmentId = :treatmentId AND t.experiment.site.owner.id = :ownerId",
                        Treatment.class)
                .setParameter("treatmentId", treatmentId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Treatment not found"));
    }

    private GrowthStage requireOwnedGrowthStage(UUID stageId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT g FROM GrowthStage g WHERE g.stageId = :stageId AND g.experiment.site.owner.id = :ownerId",
                        GrowthStage.class)
                .setParameter("stageId", stageId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Growth stage not found"));
    }

    private User currentUser() {
        return currentUserProvider.requireUser();
    }
}
