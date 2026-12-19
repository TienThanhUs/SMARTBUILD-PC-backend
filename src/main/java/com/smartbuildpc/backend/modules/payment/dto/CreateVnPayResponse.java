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
public class CreateVnPayResponse {

    private Long orderId;
    private String transactionRef;
    private BigDecimal amount;
    private String paymentUrl;
}
