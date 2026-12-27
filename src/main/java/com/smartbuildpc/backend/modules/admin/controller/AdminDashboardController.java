package com.smartbuildpc.backend.modules.admin.controller;

import com.smartbuildpc.backend.modules.admin.dto.AdminRevenueDashboardResponse;
import com.smartbuildpc.backend.modules.admin.service.AdminDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin - Dashboard", description = "API thống kê doanh thu và tổng quan hệ thống")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @GetMapping("/revenue")
    @Operation(summary = "Thống kê doanh thu theo khoảng ngày (groupBy: DAY | MONTH)")
    public ResponseEntity<AdminRevenueDashboardResponse> getRevenueDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") String groupBy
    ) {
        return ResponseEntity.ok(adminDashboardService.getRevenueDashboard(from, to, groupBy));
    }
}
