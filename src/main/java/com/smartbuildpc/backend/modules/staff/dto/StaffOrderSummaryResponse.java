package com.smartbuildpc.backend.modules.staff.dto;

import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.entity.ShippingAddressSnapshot;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffOrderSummaryResponse {

    private Long id;
    private Long orderId;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalPrice;
    private long itemCount;
    private ShippingAddressSnapshot shippingAddressSnapshot;
    private Instant createdAt;
    private Instant updatedAt;

    public static StaffOrderSummaryResponse from(Order order, long itemCount) {
        return StaffOrderSummaryResponse.builder()
                .id(order.getId())
                .orderId(order.getId())
                .userId(order.getUser().getId())
                .customerName(order.getUser().getFullName())
                .customerEmail(order.getUser().getEmail())
                .customerPhone(order.getUser().getPhone())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .totalAmount(order.getTotalAmount())
                .discountAmount(order.getDiscountAmount())
                .finalPrice(order.getFinalPrice())
                .itemCount(itemCount)
                .shippingAddressSnapshot(order.getShippingAddressSnapshot())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
