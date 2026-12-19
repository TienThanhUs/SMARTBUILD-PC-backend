package com.smartbuildpc.backend.modules.order.controller;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.modules.order.dto.OrderDetailResponse;
import com.smartbuildpc.backend.modules.order.dto.OrderSummaryResponse;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.service.OrderService;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Customer Orders", description = "API theo dõi và hủy đơn hàng phía khách hàng")
public class OrderController {

    private final OrderService orderService;

    @GetMapping("/my")
    @Operation(summary = "Lấy lịch sử đơn hàng của người dùng hiện tại (phân trang, lọc theo status)")
    public ResponseEntity<PageResponse<OrderSummaryResponse>> getMyOrders(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page phải >= 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "size phải >= 1") @Max(value = 100, message = "size tối đa 100") int size
    ) {
        return ResponseEntity.ok(orderService.getMyOrders(principal.getId(), status, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết đơn hàng của người dùng hiện tại")
    public ResponseEntity<OrderDetailResponse> getOrderDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(orderService.getOrderDetail(principal.getId(), id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Hủy đơn hàng (chỉ cho phép khi đúng chủ đơn và status = PENDING)")
    public ResponseEntity<OrderDetailResponse> cancelOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(orderService.cancelOrder(principal.getId(), id));
    }
}
