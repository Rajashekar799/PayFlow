package com.payflow.controller;

import com.payflow.dto.DashboardStatsResponse;
import com.payflow.security.CurrentUser;
import com.payflow.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Merchant payment statistics")
public class DashboardController {

    private final DashboardService dashboardService;
    private final CurrentUser currentUser;

    public DashboardController(DashboardService dashboardService, CurrentUser currentUser) {
        this.dashboardService = dashboardService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Get merchant dashboard statistics and recent transactions")
    public DashboardStatsResponse stats() {
        return dashboardService.merchantStats(currentUser.id());
    }
}
