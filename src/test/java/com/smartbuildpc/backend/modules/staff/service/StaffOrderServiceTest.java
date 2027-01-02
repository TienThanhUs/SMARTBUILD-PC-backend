package com.smartbuildpc.backend.modules.staff.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.service.CouponService;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.staff.dto.UpdateOrderStatusResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StaffOrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CouponService couponService;

    @InjectMocks
    private StaffOrderService staffOrderService;

    @Test
    @DisplayName("Chuyển đơn ASSEMBLING -> DA_GIAO (mã tiếng Việt) cập nhật COD thành PAID")
    void updateOrderStatus_assemblingToDeliveredCod_marksPaid() {
        Order order = Order.builder()
                .id(12L)
                .status(OrderStatus.ASSEMBLING)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .build();

        given(orderRepository.findDetailById(12L)).willReturn(Optional.of(order));
        given(orderRepository.save(any(Order.class))).willAnswer(inv -> inv.getArgument(0));

        UpdateOrderStatusResponse res = staffOrderService.updateOrderStatus(12L, "DA_GIAO", 2L);

        assertThat(res.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(res.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    @DisplayName("Staff hủy đơn PENDING hoàn lại tồn kho, bật ACTIVE nếu hết hàng, giảm coupon và đánh FAILED cho VNPay")
    void updateOrderStatus_pendingToCancelled_restoresInventoryAndCoupon() {
        Product product = Product.builder()
                .id(3L)
                .stockQuantity(0)
                .status(ProductStatus.OUT_OF_STOCK)
                .build();
        OrderItem item = OrderItem.builder().product(product).quantity(2).build();
        Coupon coupon = Coupon.builder().id(8L).code("SALE10").build();
        Order order = Order.builder()
                .id(15L)
                .status(OrderStatus.PENDING)
                .paymentMethod(PaymentMethod.VNPAY)
                .paymentStatus(PaymentStatus.UNPAID)
                .coupon(coupon)
                .orderItems(List.of(item))
                .build();

        given(orderRepository.findDetailById(15L)).willReturn(Optional.of(order));
        given(orderRepository.save(any(Order.class))).willAnswer(inv -> inv.getArgument(0));

        UpdateOrderStatusResponse res = staffOrderService.updateOrderStatus(15L, "CANCELLED", 2L);

        assertThat(res.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(res.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(product.getStockQuantity()).isEqualTo(2);
        assertThat(product.getStatus()).isEqualTo(ProductStatus.ACTIVE);
        verify(productRepository).save(product);
        verify(couponService).decrementUsedCount(8L);
    }

    @Test
    @DisplayName("Không thể chuyển ngược từ DELIVERED về ASSEMBLING")
    void updateOrderStatus_invalidTransition_throwsConflict() {
        Order order = Order.builder().id(1L).status(OrderStatus.DELIVERED).build();
        given(orderRepository.findDetailById(1L)).willReturn(Optional.of(order));

        assertThatThrownBy(() -> staffOrderService.updateOrderStatus(1L, "ASSEMBLING", 2L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);
    }

    @Test
    @DisplayName("Lọc đơn với ngày from lớn hơn ngày to bị VALIDATION_ERROR")
    void getOrders_invalidDateRange_throwsValidationError() {
        assertThatThrownBy(() -> staffOrderService.getOrders(null, null, "2026-12-30", "2026-12-01", 0, 20, "createdAt", "desc"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    @DisplayName("OrderStatusParser hỗ trợ cả mã tiếng Anh và tiếng Việt")
    void orderStatusParser_supportsAliases() {
        assertThat(OrderStatusParser.parseRequired("CHO_XAC_NHAN")).isEqualTo(OrderStatus.PENDING);
        assertThat(OrderStatusParser.parseRequired("dang_lap_rap")).isEqualTo(OrderStatus.ASSEMBLING);
        assertThat(OrderStatusParser.parseRequired("SHIPPING")).isEqualTo(OrderStatus.SHIPPING);
        assertThat(OrderStatusParser.parseRequired("DA_GIAO")).isEqualTo(OrderStatus.DELIVERED);
        assertThat(OrderStatusParser.parseRequired("DA_HUY")).isEqualTo(OrderStatus.CANCELLED);
        assertThat(OrderStatusParser.parseOptional("  ")).isNull();
    }
}
