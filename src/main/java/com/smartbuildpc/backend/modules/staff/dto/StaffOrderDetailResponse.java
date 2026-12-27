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
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffOrderDetailResponse {

    private Long id;
    private Long orderId;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private ShippingAddressSnapshot shippingAddressSnapshot;
    private String couponCode;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalPrice;
    private List<StaffOrderItemResponse> items;
    private Instant createdAt;
    private Instant updatedAt;

    public static StaffOrderDetailResponse from(Order order) {
        return StaffOrderDetailResponse.builder()
                .id(order.getId())
                .orderId(order.getId())
                .userId(order.getUser().getId())
                .customerName(order.getUser().getFullName())
                .customerEmail(order.getUser().getEmail())
                .customerPhone(order.getUser().getPhone())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .shippingAddressSnapshot(order.getShippingAddressSnapshot())
                .couponCode(order.getCoupon() != null ? order.getCoupon().getCode() : null)
                .totalAmount(order.getTotalAmount())
                .discountAmount(order.getDiscountAmount())
                .finalPrice(order.getFinalPrice())
                .items(order.getOrderItems().stream().map(StaffOrderItemResponse::from).toList())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
