package com.smartbuildpc.backend.modules.order.controller;

import com.smartbuildpc.backend.modules.order.dto.CheckoutRequest;
import com.smartbuildpc.backend.modules.order.dto.CheckoutResponse;
import com.smartbuildpc.backend.modules.order.service.CheckoutService;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Order Checkout", description = "Đặt hàng từ giỏ hàng (COD & VNPay)")
public class CheckoutController {

    private final CheckoutService checkoutService;

    @PostMapping({"", "/checkout"})
    @Operation(summary = "Tạo đơn hàng từ giỏ hàng (hỗ trợ Idempotency-Key, COD & VNPay)")
    public ResponseEntity<CheckoutResponse> checkout(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CheckoutRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = extractClientIp(httpRequest);
        CheckoutResponse response = checkoutService.checkout(principal.getId(), request, idempotencyKey, clientIp);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
