package com.smartbuildpc.backend.modules.order.dto;

import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutResponse {

    private Long id;
    private Long orderId;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalPrice;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private OrderStatus status;
    private String paymentUrl;
    private String transactionRef;
    private Instant createdAt;
    private List<OrderItemResponse> items;
}
