package com.zetwerk.stm.controller;

import com.zetwerk.stm.dto.DashboardDtos.DashboardResponse;
import com.zetwerk.stm.dto.DashboardDtos.WarehouseDashboardResponse;
import com.zetwerk.stm.service.DashboardService;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardResponse getDashboard(
            @RequestParam(defaultValue = "10") @Min(0) int lowStockThreshold) {
        return dashboardService.getDashboard(lowStockThreshold);
    }

    @GetMapping("/warehouse")
    public WarehouseDashboardResponse getWarehouseDashboard(
            @RequestParam(defaultValue = "10") @Min(0) int lowStockThreshold) {
        return dashboardService.getWarehouseDashboard(lowStockThreshold);
    }
}
