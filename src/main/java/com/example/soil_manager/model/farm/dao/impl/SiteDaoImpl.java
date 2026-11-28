package com.example.soil_manager.model.farm.dao.impl;

import com.example.soil_manager.hibernateDao.HibernatePaginationSortingDao;
import com.example.soil_manager.model.farm.dao.ISiteDao;
import com.example.soil_manager.model.farm.entity.Site;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@Transactional
public class SiteDaoImpl extends HibernatePaginationSortingDao<UUID, Site>
        implements ISiteDao {

    public SiteDaoImpl(EntityManager entityManager) {
        super(Site.class, entityManager);
    }

    @Override
    public Site save(Site site) {
        return create(site);
    }

    @Override
    public List<Site> searchByName(String keyword) {
        return findByHql(
                """
                SELECT s FROM Site s
                WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                """,
                Map.of("keyword", keyword)
        );
    }

    @Override
    public long countByOwner(Long ownerId) {
        return entityManager.createQuery(
                        "SELECT COUNT(s) FROM Site s WHERE s.owner.id = :ownerId", Long.class)
                .setParameter("ownerId", ownerId)
                .getSingleResult();
    }

    @Override
    public List<Site> findAllByOwner(Long ownerId) {
        return entityManager.createQuery(
                        "SELECT s FROM Site s WHERE s.owner.id = :ownerId ORDER BY s.name", Site.class)
                .setParameter("ownerId", ownerId)
                .getResultList();
    }
}
