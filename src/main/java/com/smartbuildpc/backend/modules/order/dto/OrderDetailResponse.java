package com.smartbuildpc.backend.modules.order.dto;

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
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDetailResponse {

    private Long id;
    private Long userId;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private ShippingAddressSnapshot shippingAddressSnapshot;
    private String couponCode;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalPrice;
    private List<OrderItemResponse> orderItems;
    private Instant createdAt;
    private Instant updatedAt;

    public static OrderDetailResponse from(Order order) {
        List<OrderItemResponse> items = order.getOrderItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return OrderDetailResponse.builder()
                .id(order.getId())
                .userId(order.getUser().getId())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .shippingAddressSnapshot(order.getShippingAddressSnapshot())
                .couponCode(order.getCoupon() != null ? order.getCoupon().getCode() : null)
                .totalAmount(order.getTotalAmount())
                .discountAmount(order.getDiscountAmount())
                .finalPrice(order.getFinalPrice())
                .orderItems(items)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
