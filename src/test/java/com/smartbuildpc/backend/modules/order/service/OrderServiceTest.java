package com.smartbuildpc.backend.modules.order.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.service.CouponService;
import com.smartbuildpc.backend.modules.order.dto.OrderDetailResponse;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.entity.ShippingAddressSnapshot;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CouponService couponService;

    @InjectMocks
    private OrderService orderService;

    @Test
    @DisplayName("Hủy đơn PENDING thành công: chuyển CANCELLED, hoàn tồn kho, bật lại ACTIVE nếu OUT_OF_STOCK, giảm usedCount coupon")
    void cancelOrder_pendingOwnedOrder_restoresStockReactivatesProductAndDecrementsCoupon() {
        User owner = User.builder().id(1L).fullName("Thiên").build();
        Coupon coupon = Coupon.builder().id(9L).code("SALE10").build();

        Product outOfStockProduct = Product.builder()
                .id(100L)
                .name("RTX 4070")
                .stockQuantity(0)
                .status(ProductStatus.OUT_OF_STOCK)
                .build();

        Product discontinuedProduct = Product.builder()
                .id(101L)
                .name("Old RAM")
                .stockQuantity(0)
                .status(ProductStatus.DISCONTINUED)
                .build();

        Order order = Order.builder()
                .id(55L)
                .user(owner)
                .coupon(coupon)
                .shippingAddressSnapshot(ShippingAddressSnapshot.builder()
                        .recipientName("Thiên")
                        .phone("0912345678")
                        .street("227 NVC")
                        .city("HCM")
                        .build())
                .totalAmount(new BigDecimal("15000000"))
                .discountAmount(new BigDecimal("500000"))
                .finalPrice(new BigDecimal("14500000"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .status(OrderStatus.PENDING)
                .build();

        OrderItem item1 = OrderItem.builder()
                .id(1L)
                .order(order)
                .product(outOfStockProduct)
                .productNameSnapshot("RTX 4070")
                .unitPrice(new BigDecimal("14000000"))
                .quantity(1)
                .subtotal(new BigDecimal("14000000"))
                .build();
        OrderItem item2 = OrderItem.builder()
                .id(2L)
                .order(order)
                .product(discontinuedProduct)
                .productNameSnapshot("Old RAM")
                .unitPrice(new BigDecimal("500000"))
                .quantity(2)
                .subtotal(new BigDecimal("1000000"))
                .build();
        order.setOrderItems(List.of(item1, item2));

        given(orderRepository.findDetailById(55L)).willReturn(Optional.of(order));
        given(orderRepository.save(any(Order.class))).willAnswer(inv -> inv.getArgument(0));

        OrderDetailResponse response = orderService.cancelOrder(1L, 55L);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(outOfStockProduct.getStockQuantity()).isEqualTo(1);
        assertThat(outOfStockProduct.getStatus()).isEqualTo(ProductStatus.ACTIVE);
        // Sản phẩm DISCONTINUED được hoàn tồn kho nhưng không tự bật lại ACTIVE
        assertThat(discontinuedProduct.getStockQuantity()).isEqualTo(2);
        assertThat(discontinuedProduct.getStatus()).isEqualTo(ProductStatus.DISCONTINUED);

        verify(couponService).decrementUsedCount(9L);
    }

    @Test
    @DisplayName("Không thể hủy đơn khi không phải PENDING (trả 409 CONFLICT_STATE)")
    void cancelOrder_nonPendingOrder_throwsConflictState() {
        User owner = User.builder().id(1L).build();
        Order order = Order.builder().id(56L).user(owner).status(OrderStatus.ASSEMBLING).build();
        given(orderRepository.findDetailById(56L)).willReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder(1L, 56L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CONFLICT_STATE));
    }

    @Test
    @DisplayName("Xem hoặc hủy đơn của người dùng khác bị chặn 403 FORBIDDEN")
    void getOrCancelOrder_otherUsersOrder_throwsForbidden() {
        User otherOwner = User.builder().id(2L).build();
        Order order = Order.builder().id(57L).user(otherOwner).status(OrderStatus.PENDING).build();
        given(orderRepository.findDetailById(57L)).willReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.getOrderDetail(1L, 57L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.FORBIDDEN));

        assertThatThrownBy(() -> orderService.cancelOrder(1L, 57L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.FORBIDDEN));
    }
}
