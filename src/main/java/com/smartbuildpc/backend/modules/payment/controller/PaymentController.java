package com.smartbuildpc.backend.modules.payment.controller;

import com.smartbuildpc.backend.modules.payment.dto.CreateVnPayRequest;
import com.smartbuildpc.backend.modules.payment.dto.CreateVnPayResponse;
import com.smartbuildpc.backend.modules.payment.dto.VnPayCallbackResponse;
import com.smartbuildpc.backend.modules.payment.service.PaymentService;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment (VNPay)", description = "Khởi tạo & Xác thực giao dịch thanh toán VNPay")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/vnpay/create")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Khởi tạo link thanh toán VNPay cho đơn hàng PENDING")
    public ResponseEntity<CreateVnPayResponse> createVnPayPayment(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateVnPayRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = extractClientIp(httpRequest);
        return ResponseEntity.ok(paymentService.createVnPayPayment(request.getOrderId(), principal.getId(), clientIp));
    }

    @GetMapping("/vnpay-callback")
    @Operation(summary = "Xác thực chữ ký, số tiền và cập nhật trạng thái giao dịch VNPay")
    public ResponseEntity<VnPayCallbackResponse> vnPayCallback(@RequestParam Map<String, String> params) {
        return ResponseEntity.ok(paymentService.handleVnPayCallback(params));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
