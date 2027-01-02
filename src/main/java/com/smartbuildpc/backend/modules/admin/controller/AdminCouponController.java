package com.smartbuildpc.backend.modules.admin.controller;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminCouponRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminCouponResponse;
import com.smartbuildpc.backend.modules.admin.dto.UpdateStatusRequest;
import com.smartbuildpc.backend.modules.admin.service.AdminCouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/coupons")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin - Coupons", description = "API quản lý mã giảm giá dành cho Admin")
public class AdminCouponController {

    private final AdminCouponService adminCouponService;

    @GetMapping
    @Operation(summary = "Lấy danh sách mã giảm giá (lọc và sắp xếp)")
    public ResponseEntity<PageResponse<AdminCouponResponse>> getCoupons(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(adminCouponService.getCoupons(active, keyword, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết mã giảm giá")
    public ResponseEntity<AdminCouponResponse> getCouponById(@PathVariable Long id) {
        return ResponseEntity.ok(adminCouponService.getCouponById(id));
    }

    @PostMapping
    @Operation(summary = "Tạo mã giảm giá mới")
    public ResponseEntity<AdminCouponResponse> createCoupon(
            @Valid @RequestBody AdminCouponRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminCouponService.createCoupon(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật mã giảm giá")
    public ResponseEntity<AdminCouponResponse> updateCoupon(
            @PathVariable Long id,
            @Valid @RequestBody AdminCouponRequest request
    ) {
        return ResponseEntity.ok(adminCouponService.updateCoupon(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Bật hoặc tắt mã giảm giá")
    public ResponseEntity<AdminCouponResponse> updateCouponStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return ResponseEntity.ok(adminCouponService.updateCouponStatus(id, request.getIsActive()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa mã giảm giá (chỉ khi chưa có lượt sử dụng)")
    public ResponseEntity<Void> deleteCoupon(@PathVariable Long id) {
        adminCouponService.deleteCoupon(id);
        return ResponseEntity.noContent().build();
    }
}
