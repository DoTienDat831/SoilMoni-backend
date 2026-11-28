package com.example.soil_manager.rest;

// Khai báo hợp đồng Rest cho các API quản lý site và plot

import com.example.soil_manager.model.farm.dto.PlotRequest;
import com.example.soil_manager.model.farm.dto.PlotResponse;
import com.example.soil_manager.model.farm.dto.SiteRequest;
import com.example.soil_manager.model.farm.dto.SiteResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("/api/sites") // URL gốc và khai báo interface
public interface FarmRest {

    // Tạo site
    @PostMapping // Nhận request HTTP POST
    @ResponseStatus(HttpStatus.CREATED) // Trả HTTP 201 Created nếu tạo thành công.
    SiteResponse createSite(@Valid @RequestBody SiteRequest request); // Kiểu dữ liệu body phản hồi
    // @Valid - Kiểm tra các ràng buộc trong SiteRequest
    // @RequestBody - Đọc JSON trong request body và chuyển thành SiteRequest

    // Lấy danh sách site
    @GetMapping
    List<SiteResponse> getSites(); // d trả về danh sách site dưới dạng List<SiteResponse>

    // Lấy một site theo ID
    @GetMapping("/{siteId}")
    SiteResponse getSite(@PathVariable UUID siteId);

    // Cập nhật site
    @PutMapping("/{siteId}")
    SiteResponse updateSite(@PathVariable UUID siteId, @Valid @RequestBody SiteRequest request);

    // Xóa site
    @DeleteMapping("/{siteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSite(@PathVariable UUID siteId);

    // Lấy các plot thuộc site
    @GetMapping("/{siteId}/plots")
    List<PlotResponse> getPlots(@PathVariable UUID siteId);

    // Tạo plot trong một site
    @PostMapping("/{siteId}/plots")
    @ResponseStatus(HttpStatus.CREATED)
    PlotResponse createPlot(@PathVariable UUID siteId, @Valid @RequestBody PlotRequest request);

    // Cập nhật plot
    @PutMapping("/plots/{plotId}")
    PlotResponse updatePlot(@PathVariable UUID plotId, @Valid @RequestBody PlotRequest request);

    // Xóa plot
    @DeleteMapping("/plots/{plotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePlot(@PathVariable UUID plotId);
}
