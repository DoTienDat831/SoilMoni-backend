package com.example.soil_manager.model.farm.dao;

import com.example.soil_manager.hibernateDao.IPaginationSortingDao;
import com.example.soil_manager.model.farm.entity.Plot;
import java.util.List;
import java.util.UUID;

public interface IPlotDao extends IPaginationSortingDao<UUID, Plot> {
    List<Plot> findBySiteId(UUID siteId);
}
