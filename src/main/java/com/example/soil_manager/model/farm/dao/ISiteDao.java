package com.example.soil_manager.model.farm.dao;

import com.example.soil_manager.hibernateDao.IPaginationSortingDao;
import com.example.soil_manager.model.farm.entity.Site;

import java.util.List;
import java.util.UUID;

public interface ISiteDao extends IPaginationSortingDao<UUID, Site> {

    Site save(Site site);

    List<Site> searchByName(String keyword);

    long countByOwner(Long ownerId);

    List<Site> findAllByOwner(Long ownerId);
}
