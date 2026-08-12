package com.payflow.controller;

import com.payflow.dto.AdminStatsResponse;
import com.payflow.dto.MerchantDto;
import com.payflow.dto.PageResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.PaymentStatus;
import com.payflow.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "System-level administration endpoints (ADMIN only)")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/merchants")
    @Operation(summary = "List all registered merchants")
    public PageResponse<MerchantDto> merchants(@PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return adminService.listMerchants(pageable);
    }

    @GetMapping("/transactions")
    @Operation(summary = "List all transactions across merchants")
    public PageResponse<PaymentResponse> transactions(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return adminService.listTransactions(status, from, to, pageable);
    }

    @GetMapping("/stats")
    @Operation(summary = "Get system-level payment statistics")
    public AdminStatsResponse stats() {
        return adminService.stats();
    }
}
