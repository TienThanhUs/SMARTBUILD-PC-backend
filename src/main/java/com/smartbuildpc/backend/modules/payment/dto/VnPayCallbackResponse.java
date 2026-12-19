package com.smartbuildpc.backend.modules.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VnPayCallbackResponse {

    private boolean success;
    private Long orderId;
    private String transactionRef;
    private BigDecimal amount;
    private String paymentStatus;
    private String message;
}
