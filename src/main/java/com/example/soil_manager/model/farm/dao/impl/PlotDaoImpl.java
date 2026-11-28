package com.example.soil_manager.model.farm.dao.impl;

import com.example.soil_manager.hibernateDao.HibernatePaginationSortingDao;
import com.example.soil_manager.model.farm.dao.IPlotDao;
import com.example.soil_manager.model.farm.entity.Plot;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class PlotDaoImpl extends HibernatePaginationSortingDao<UUID, Plot> implements IPlotDao {
    public PlotDaoImpl(EntityManager entityManager) { super(Plot.class, entityManager); }

    @Override
    public List<Plot> findBySiteId(UUID siteId) {
        return entityManager.createQuery("SELECT p FROM Plot p WHERE p.site.siteId = :siteId ORDER BY p.name", Plot.class)
                .setParameter("siteId", siteId).getResultList();
    }
}
