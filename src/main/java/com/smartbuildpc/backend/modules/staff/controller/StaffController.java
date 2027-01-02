package com.smartbuildpc.backend.modules.staff.controller;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.modules.staff.dto.AdjustStockRequest;
import com.smartbuildpc.backend.modules.staff.dto.AdjustStockResponse;
import com.smartbuildpc.backend.modules.staff.dto.StaffInventoryItemResponse;
import com.smartbuildpc.backend.modules.staff.dto.StaffOrderDetailResponse;
import com.smartbuildpc.backend.modules.staff.dto.StaffOrderSummaryResponse;
import com.smartbuildpc.backend.modules.staff.dto.UpdateOrderStatusRequest;
import com.smartbuildpc.backend.modules.staff.dto.UpdateOrderStatusResponse;
import com.smartbuildpc.backend.modules.staff.service.StaffInventoryService;
import com.smartbuildpc.backend.modules.staff.service.StaffOrderService;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/staff")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Staff Portal", description = "API dành cho nhân viên quản lý đơn hàng và tồn kho")
public class StaffController {

    private final StaffOrderService staffOrderService;
    private final StaffInventoryService staffInventoryService;

    @GetMapping("/orders")
    @Operation(summary = "Xem danh sách đơn hàng (lọc theo trạng thái, từ khóa, khoảng ngày và sắp xếp)")
    public ResponseEntity<PageResponse<StaffOrderSummaryResponse>> getOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(staffOrderService.getOrders(status, keyword, from, to, page, size, sortBy, sortDir));
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "Xem chi tiết đơn hàng")
    public ResponseEntity<StaffOrderDetailResponse> getOrderDetail(@PathVariable Long id) {
        return ResponseEntity.ok(staffOrderService.getOrderDetail(id));
    }

    @PatchMapping("/orders/{id}/status")
    @Operation(summary = "Cập nhật trạng thái đơn hàng")
    public ResponseEntity<UpdateOrderStatusResponse> updateOrderStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(staffOrderService.updateOrderStatus(id, request.getStatus(), principal.getId()));
    }

    @GetMapping("/inventory")
    @Operation(summary = "Xem danh sách tồn kho (lọc theo danh mục, từ khóa, sắp hết hàng và sắp xếp)")
    public ResponseEntity<PageResponse<StaffInventoryItemResponse>> getInventory(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean lowStock,
            @RequestParam(required = false) Integer threshold,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(staffInventoryService.getInventory(categoryId, keyword, lowStock, threshold, page, size, sortBy, sortDir));
    }

    @PostMapping("/inventory/{productId}/adjust")
    @Operation(summary = "Điều chỉnh tồn kho sản phẩm (tăng/giảm kèm lý do)")
    public ResponseEntity<AdjustStockResponse> adjustStock(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long productId,
            @Valid @RequestBody AdjustStockRequest request
    ) {
        return ResponseEntity.ok(staffInventoryService.adjustStock(productId, request, principal.getId()));
    }
}
