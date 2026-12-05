package com.example.soil_manager.model.biochar.service;

import com.example.soil_manager.config.CurrentUserProvider;
import com.example.soil_manager.exception.BusinessRuleException;
import com.example.soil_manager.exception.ConflictException;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.biochar.dto.*;
import com.example.soil_manager.model.biochar.entity.BiocharBatch;
import com.example.soil_manager.model.biochar.entity.EnrichmentBatch;
import com.example.soil_manager.model.biochar.entity.EnrichmentResult;
import com.example.soil_manager.model.biochar.entity.FeedstockBatch;
import com.example.soil_manager.model.biochar.enums.EnrichmentStatus;
import com.example.soil_manager.model.biochar.enums.PyrolysisStatus;
import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class BiocharWorkflowService {

    private final EntityManager entityManager;
    private final CurrentUserProvider currentUserProvider;

    public BiocharWorkflowService(EntityManager entityManager, CurrentUserProvider currentUserProvider) {
        this.entityManager = entityManager;
        this.currentUserProvider = currentUserProvider;
    }

    // --- 1. Feedstock Batches ---

    @Transactional(readOnly = true)
    public List<FeedstockBatchResponse> getFeedstockBatches(UUID siteId) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        return entityManager.createQuery(
                        "SELECT f FROM FeedstockBatch f WHERE f.site.siteId = :siteId "
                                + "ORDER BY f.collectedDate DESC, f.createdAt DESC",
                        FeedstockBatch.class)
                .setParameter("siteId", siteId)
                .getResultList().stream().map(FeedstockBatchResponse::from).toList();
    }

    public FeedstockBatchResponse createFeedstockBatch(UUID siteId, CreateFeedstockBatchRequest request) {
        Site site = requireOwnedSite(siteId, currentUserProvider.requireUserId());
        LocalDate date = request.collectedDate() == null ? LocalDate.now() : request.collectedDate();
        String code = generateCode("FS", date);
        FeedstockBatch batch = new FeedstockBatch(
                site,
                code,
                request.feedstockType(),
                request.sourceLocation(),
                request.collectedKg(),
                request.moisturePct(),
                date,
                request.notes()
        );
        entityManager.persist(batch);
        entityManager.flush();
        return FeedstockBatchResponse.from(batch);
    }

    public void deleteFeedstockBatch(UUID feedstockId) {
        FeedstockBatch batch = requireOwnedFeedstock(feedstockId, currentUserProvider.requireUserId());
        Long usedCount = entityManager.createQuery(
                        "SELECT COUNT(b) FROM BiocharBatch b WHERE b.feedstock.feedstockId = :id", Long.class)
                .setParameter("id", feedstockId)
                .getSingleResult();
        if (usedCount > 0) {
            throw new ConflictException("Cannot delete feedstock batch that has pyrolysis biochar batches");
        }
        entityManager.remove(batch);
    }

    // --- 2. Biochar Batches (Pyrolysis) ---

    @Transactional(readOnly = true)
    public List<BiocharBatchResponse> getBiocharBatches(UUID siteId, PyrolysisStatus status) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        String jpql = status == null
                ? "SELECT b FROM BiocharBatch b JOIN FETCH b.feedstock WHERE b.site.siteId = :siteId ORDER BY b.productionDate DESC, b.createdAt DESC"
                : "SELECT b FROM BiocharBatch b JOIN FETCH b.feedstock WHERE b.site.siteId = :siteId AND b.status = :status ORDER BY b.productionDate DESC, b.createdAt DESC";
        var query = entityManager.createQuery(jpql, BiocharBatch.class).setParameter("siteId", siteId);
        if (status != null) query.setParameter("status", status);
        return query.getResultList().stream().map(BiocharBatchResponse::from).toList();
    }

    public BiocharBatchResponse createBiocharBatch(UUID siteId, CreateBiocharBatchRequest request) {
        Long ownerId = currentUserProvider.requireUserId();
        Site site = requireOwnedSite(siteId, ownerId);

        FeedstockBatch feedstock = entityManager.createQuery(
                        "SELECT f FROM FeedstockBatch f WHERE f.feedstockId = :id AND f.site.siteId = :siteId",
                        FeedstockBatch.class)
                .setParameter("id", request.feedstockId())
                .setParameter("siteId", siteId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Feedstock batch not found in this site"));

        try {
            feedstock.consume(request.inputKg());
        } catch (IllegalStateException ex) {
            throw new BusinessRuleException(ex.getMessage());
        }

        LocalDate prodDate = request.productionDate() == null ? LocalDate.now() : request.productionDate();
        String code = generateCode("BC", prodDate);
        BiocharBatch batch = new BiocharBatch(
                site,
                feedstock,
                code,
                request.inputKg(),
                request.pyrolysisTempC(),
                request.pyrolysisDurationMin(),
                prodDate
        );
        entityManager.persist(batch);
        entityManager.flush();
        return BiocharBatchResponse.from(batch);
    }

    public BiocharBatchResponse updateBiocharBatch(UUID biocharId, UpdateBiocharBatchRequest request) {
        BiocharBatch batch = requireOwnedBiochar(biocharId, currentUserProvider.requireUserId());
        batch.updatePyrolysisOutcome(request.outputKg(), request.rawPh(), request.rawCarbonPct(), request.status());
        entityManager.flush();
        return BiocharBatchResponse.from(batch);
    }

    public void deleteBiocharBatch(UUID biocharId) {
        BiocharBatch batch = requireOwnedBiochar(biocharId, currentUserProvider.requireUserId());
        Long usedCount = entityManager.createQuery(
                        "SELECT COUNT(e) FROM EnrichmentBatch e WHERE e.biocharBatch.biocharId = :id", Long.class)
                .setParameter("id", biocharId)
                .getSingleResult();
        if (usedCount > 0) {
            throw new ConflictException("Cannot delete biochar batch that has enrichment batches");
        }
        batch.getFeedstock().restore(batch.getInputKg());
        entityManager.remove(batch);
    }

    // --- 3. Enrichment Batches ---

    @Transactional(readOnly = true)
    public List<EnrichmentBatchResponse> getEnrichmentBatches(UUID siteId, EnrichmentStatus status) {
        requireOwnedSite(siteId, currentUserProvider.requireUserId());
        String jpql = status == null
                ? "SELECT e FROM EnrichmentBatch e JOIN FETCH e.biocharBatch b JOIN FETCH b.feedstock WHERE e.site.siteId = :siteId ORDER BY e.createdAt DESC"
                : "SELECT e FROM EnrichmentBatch e JOIN FETCH e.biocharBatch b JOIN FETCH b.feedstock WHERE e.site.siteId = :siteId AND e.status = :status ORDER BY e.createdAt DESC";
        var query = entityManager.createQuery(jpql, EnrichmentBatch.class).setParameter("siteId", siteId);
        if (status != null) query.setParameter("status", status);
        List<EnrichmentBatch> batches = query.getResultList();
        if (batches.isEmpty()) return List.of();

        Map<UUID, EnrichmentResultResponse> latestByBatch = loadLatestResults(
                batches.stream().map(EnrichmentBatch::getEnrichmentId).toList()
        );
        return batches.stream()
                .map(b -> EnrichmentBatchResponse.from(b, latestByBatch.get(b.getEnrichmentId())))
                .toList();
    }

    public EnrichmentBatchResponse createEnrichmentBatch(UUID siteId, CreateEnrichmentBatchRequest request) {
        Long ownerId = currentUserProvider.requireUserId();
        Site site = requireOwnedSite(siteId, ownerId);

        BiocharBatch biochar = entityManager.createQuery(
                        "SELECT b FROM BiocharBatch b JOIN FETCH b.feedstock WHERE b.biocharId = :id AND b.site.siteId = :siteId",
                        BiocharBatch.class)
                .setParameter("id", request.biocharId())
                .setParameter("siteId", siteId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Biochar batch not found in this site"));

        if (biochar.getStatus() != PyrolysisStatus.COMPLETED) {
            throw new BusinessRuleException("Biochar batch must be COMPLETED before starting enrichment");
        }

        String code = generateCode("EN", LocalDate.now());
        EnrichmentBatch batch = new EnrichmentBatch(
                site,
                biochar,
                code,
                request.biocharUsedKg(),
                request.enrichmentMethod(),
                request.additiveDetails(),
                request.durationHours()
        );
        entityManager.persist(batch);
        entityManager.flush();
        return EnrichmentBatchResponse.from(batch, null);
    }

    public EnrichmentBatchResponse updateEnrichmentStatus(UUID enrichmentId, UpdateEnrichmentStatusRequest request) {
        EnrichmentBatch batch = requireOwnedEnrichment(enrichmentId, currentUserProvider.requireUserId());
        if (request.status() == EnrichmentStatus.RELEASED) {
            Long passedCount = entityManager.createQuery(
                            "SELECT COUNT(r) FROM EnrichmentResult r WHERE r.enrichmentBatch.enrichmentId = :id AND r.passed = true",
                            Long.class)
                    .setParameter("id", enrichmentId)
                    .getSingleResult();
            if (passedCount == 0) {
                throw new BusinessRuleException("Cannot release batch without a passing QC & safety result (PAH Compliant & Heavy Metals Pass)");
            }
        }
        batch.updateStatus(request.status());
        entityManager.flush();
        Map<UUID, EnrichmentResultResponse> latest = loadLatestResults(List.of(enrichmentId));
        return EnrichmentBatchResponse.from(batch, latest.get(enrichmentId));
    }

    public void deleteEnrichmentBatch(UUID enrichmentId) {
        EnrichmentBatch batch = requireOwnedEnrichment(enrichmentId, currentUserProvider.requireUserId());
        Long usedCount = entityManager.createQuery(
                        "SELECT COUNT(a) FROM TreatmentApplication a WHERE a.enrichmentBatch.enrichmentId = :id",
                        Long.class)
                .setParameter("id", enrichmentId)
                .getSingleResult();
        if (usedCount > 0) {
            throw new ConflictException("Cannot delete an enrichment batch that is applied to an experiment");
        }
        entityManager.createQuery("DELETE FROM EnrichmentResult r WHERE r.enrichmentBatch.enrichmentId = :id")
                .setParameter("id", enrichmentId)
                .executeUpdate();
        entityManager.remove(batch);
    }

    // --- 4. Enrichment QC Results ---

    @Transactional(readOnly = true)
    public List<EnrichmentResultResponse> getEnrichmentResults(UUID enrichmentId) {
        requireOwnedEnrichment(enrichmentId, currentUserProvider.requireUserId());
        return entityManager.createQuery(
                        "SELECT r FROM EnrichmentResult r WHERE r.enrichmentBatch.enrichmentId = :id ORDER BY r.testedAt DESC",
                        EnrichmentResult.class)
                .setParameter("id", enrichmentId)
                .getResultList().stream().map(EnrichmentResultResponse::from).toList();
    }

    public EnrichmentResultResponse addEnrichmentResult(UUID enrichmentId, CreateEnrichmentResultRequest request) {
        EnrichmentBatch batch = requireOwnedEnrichment(enrichmentId, currentUserProvider.requireUserId());
        EnrichmentResult result = new EnrichmentResult(
                batch,
                request.ph(),
                request.ec(),
                request.carbonPct(),
                request.moisturePct(),
                request.pahStatus(),
                request.heavyMetalsStatus(),
                request.reviewedBy(),
                request.notes()
        );
        entityManager.persist(result);
        if (batch.getStatus() == EnrichmentStatus.ENRICHING) {
            batch.updateStatus(EnrichmentStatus.QC_REVIEW);
        }
        entityManager.flush();
        return EnrichmentResultResponse.from(result);
    }

    // --- Helpers ---

    private Map<UUID, EnrichmentResultResponse> loadLatestResults(List<UUID> enrichmentIds) {
        List<EnrichmentResult> results = entityManager.createQuery(
                        "SELECT r FROM EnrichmentResult r WHERE r.enrichmentBatch.enrichmentId IN :ids "
                                + "ORDER BY r.testedAt DESC",
                        EnrichmentResult.class)
                .setParameter("ids", enrichmentIds)
                .getResultList();
        Map<UUID, EnrichmentResultResponse> map = new HashMap<>();
        for (EnrichmentResult r : results) {
            map.putIfAbsent(r.getEnrichmentBatch().getEnrichmentId(), EnrichmentResultResponse.from(r));
        }
        return map;
    }

    private String generateCode(String prefix, LocalDate date) {
        String yearSuffix = String.format(Locale.ROOT, "%02d", date.getYear() % 100);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return prefix + "-" + yearSuffix + "-" + suffix;
    }

    private Site requireOwnedSite(UUID siteId, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT s FROM Site s WHERE s.siteId = :siteId AND s.owner.id = :ownerId", Site.class)
                .setParameter("siteId", siteId)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Site not found"));
    }

    private FeedstockBatch requireOwnedFeedstock(UUID id, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT f FROM FeedstockBatch f WHERE f.feedstockId = :id AND f.site.owner.id = :ownerId",
                        FeedstockBatch.class)
                .setParameter("id", id)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Feedstock batch not found"));
    }

    private BiocharBatch requireOwnedBiochar(UUID id, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT b FROM BiocharBatch b JOIN FETCH b.feedstock WHERE b.biocharId = :id AND b.site.owner.id = :ownerId",
                        BiocharBatch.class)
                .setParameter("id", id)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Biochar batch not found"));
    }

    private EnrichmentBatch requireOwnedEnrichment(UUID id, Long ownerId) {
        return entityManager.createQuery(
                        "SELECT e FROM EnrichmentBatch e JOIN FETCH e.biocharBatch b JOIN FETCH b.feedstock "
                                + "WHERE e.enrichmentId = :id AND e.site.owner.id = :ownerId",
                        EnrichmentBatch.class)
                .setParameter("id", id)
                .setParameter("ownerId", ownerId)
                .getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Enrichment batch not found"));
    }
}
