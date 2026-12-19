package com.smartbuildpc.backend.modules.payment.controller;

import com.smartbuildpc.backend.modules.payment.dto.VnPayCallbackResponse;
import com.smartbuildpc.backend.modules.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("dev")
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Dev Mock", description = "Endpoint xác nhận thanh toán giả lập (chỉ bật ở profile dev)")
public class PaymentDevController {

    private final PaymentService paymentService;

    @PostMapping("/mock-confirm/{transactionRef}")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Xác nhận thanh toán VNPay giả lập (chỉ dùng ở dev)")
    public ResponseEntity<VnPayCallbackResponse> mockConfirm(@PathVariable String transactionRef) {
        return ResponseEntity.ok(paymentService.mockConfirmSuccess(transactionRef));
    }
}
