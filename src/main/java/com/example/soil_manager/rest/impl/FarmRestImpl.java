package com.example.soil_manager.rest.impl;

// Triển khai các endpoint được khai báo trong FarmRest

// Các DTO dùng làm tham số đầu vào hoặc kiểu trả về cho API.
import com.example.soil_manager.model.farm.dto.PlotRequest;
import com.example.soil_manager.model.farm.dto.PlotResponse;
import com.example.soil_manager.model.farm.dto.SiteRequest;
import com.example.soil_manager.model.farm.dto.SiteResponse;

import com.example.soil_manager.model.farm.service.FarmService;
import com.example.soil_manager.rest.FarmRest;

import org.springframework.web.bind.annotation.RestController;

import java.util.List; // List dùng cho các API trả về nhiều site hoặc plot.
import java.util.UUID; // Dùng làm kiểu ID của site và plot

@RestController // Đăng ký lớp làm REST controller
public class FarmRestImpl implements FarmRest { // lớp phải cung cấp phần triển khai cho tất cả method trong interface FarmRest
    // Nhận FarmService qua constructor
    private final FarmService farmService;

    public FarmRestImpl(FarmService farmService) {
        this.farmService = farmService;
    }

    @Override // báo cho Java biết method này đang triển khai method đã khai báo trong FarmRest.
    public SiteResponse createSite(SiteRequest request) { // Các method chuyển tiếp sang service
        return farmService.createSite(request);
    }

    @Override
    public List<SiteResponse> getSites() {
        return farmService.getSites();
    }

    @Override
    public SiteResponse getSite(UUID siteId) {
        return farmService.getSite(siteId);
    }

    @Override
    public SiteResponse updateSite(UUID siteId, SiteRequest request) {
        return farmService.updateSite(siteId, request);
    }

    @Override
    public void deleteSite(UUID siteId) {
        farmService.deleteSite(siteId);
    }

    @Override
    public List<PlotResponse> getPlots(UUID siteId) {
        return farmService.getPlots(siteId);
    }

    @Override
    public PlotResponse createPlot(UUID siteId, PlotRequest request) {
        return farmService.createPlot(siteId, request);
    }

    @Override
    public PlotResponse updatePlot(UUID plotId, PlotRequest request) {
        return farmService.updatePlot(plotId, request);
    }

    @Override
    public void deletePlot(UUID plotId) {
        farmService.deletePlot(plotId);
    }
}
