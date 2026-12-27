package com.smartbuildpc.backend.modules.staff.dto;

import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOrderStatusResponse {

    private Long id;
    private Long orderId;
    private OrderStatus status;
    private PaymentStatus paymentStatus;
    private Instant updatedAt;
}
