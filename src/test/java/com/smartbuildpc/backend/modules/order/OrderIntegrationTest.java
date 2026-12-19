package com.smartbuildpc.backend.modules.order;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.catalog.entity.Category;
import com.smartbuildpc.backend.modules.catalog.entity.Product;
import com.smartbuildpc.backend.modules.catalog.entity.ProductStatus;
import com.smartbuildpc.backend.modules.catalog.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ProductRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ReviewRepository;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import com.smartbuildpc.backend.modules.coupon.repository.CouponRepository;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.entity.ShippingAddressSnapshot;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String ownerToken;
    private String otherToken;
    private Product outOfStockProduct;
    private Coupon coupon;
    private Order pendingOrder;
    private Order assemblingOrder;

    @BeforeEach
    void setUp() {
        cleanDatabase();

        User owner = userRepository.save(User.builder()
                .fullName("Order Owner")
                .email("owner.order@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        User other = userRepository.save(User.builder()
                .fullName("Other User")
                .email("other.order@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0987654321")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        ownerToken = jwtTokenProvider.generateToken(owner.getId(), owner.getEmail(), "CUSTOMER");
        otherToken = jwtTokenProvider.generateToken(other.getId(), other.getEmail(), "CUSTOMER");

        Category ramCat = categoryRepository.save(Category.builder()
                .code("RAM")
                .name("Bộ nhớ RAM")
                .build());

        outOfStockProduct = productRepository.save(Product.builder()
                .category(ramCat)
                .name("Corsair Vengeance DDR5 32GB")
                .brand("Corsair")
                .price(new BigDecimal("3500000.00"))
                .stockQuantity(0)
                .status(ProductStatus.OUT_OF_STOCK)
                .specs(Map.of("type", "DDR5", "capacity", "32GB"))
                .build());

        Instant now = Instant.now();
        coupon = couponRepository.save(Coupon.builder()
                .code("ORDER500")
                .discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(new BigDecimal("500000.00"))
                .minOrderValue(new BigDecimal("1000000.00"))
                .usageLimit(10)
                .usedCount(3)
                .validFrom(now.minus(1, ChronoUnit.DAYS))
                .validUntil(now.plus(7, ChronoUnit.DAYS))
                .isActive(true)
                .build());

        ShippingAddressSnapshot snapshot = ShippingAddressSnapshot.builder()
                .recipientName("Order Owner")
                .phone("0912345678")
                .street("227 Nguyễn Văn Cừ")
                .city("TP. Hồ Chí Minh")
                .build();

        pendingOrder = Order.builder()
                .user(owner)
                .shippingAddressSnapshot(snapshot)
                .coupon(coupon)
                .totalAmount(new BigDecimal("7000000.00"))
                .discountAmount(new BigDecimal("500000.00"))
                .finalPrice(new BigDecimal("6500000.00"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .status(OrderStatus.PENDING)
                .build();
        pendingOrder.setOrderItems(List.of(OrderItem.builder()
                .order(pendingOrder)
                .product(outOfStockProduct)
                .productNameSnapshot(outOfStockProduct.getName())
                .unitPrice(new BigDecimal("3500000.00"))
                .quantity(2)
                .subtotal(new BigDecimal("7000000.00"))
                .build()));
        pendingOrder = orderRepository.save(pendingOrder);

        assemblingOrder = orderRepository.save(Order.builder()
                .user(owner)
                .shippingAddressSnapshot(snapshot)
                .totalAmount(new BigDecimal("3500000.00"))
                .discountAmount(BigDecimal.ZERO)
                .finalPrice(new BigDecimal("3500000.00"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .status(OrderStatus.ASSEMBLING)
                .build());
    }

    @AfterEach
    void tearDown() {
        cleanDatabase();
    }

    private void cleanDatabase() {
        reviewRepository.deleteAll();
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        couponRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("GET /api/v1/orders/my hỗ trợ lọc status & phân trang; GET /{id} chặn người khác (403)")
    void getMyOrdersAndDetail_enforcesFilteringAndOwnership() throws Exception {
        mockMvc.perform(get("/api/v1/orders/my")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].id", is(pendingOrder.getId().intValue())))
                .andExpect(jsonPath("$.content[0].itemCount", is(1)));

        mockMvc.perform(get("/api/v1/orders/{id}", pendingOrder.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.couponCode", is("ORDER500")))
                .andExpect(jsonPath("$.shippingAddressSnapshot.recipientName", is("Order Owner")))
                .andExpect(jsonPath("$.orderItems", hasSize(1)));

        mockMvc.perform(get("/api/v1/orders/{id}", pendingOrder.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("FORBIDDEN")));
    }

    @Test
    @DisplayName("POST /api/v1/orders/{id}/cancel hoàn tồn kho, bật lại ACTIVE, giảm usedCount coupon; chặn đơn non-PENDING")
    void cancelOrder_restoresStockAndCouponAndBlocksNonPending() throws Exception {
        // Người khác hủy -> 403
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", pendingOrder.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        // Chủ đơn hủy đơn ASSEMBLING -> 409
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", assemblingOrder.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode", is("CONFLICT_STATE")));

        // Chủ đơn hủy đơn PENDING -> 200 CANCELLED
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", pendingOrder.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        Product updatedProduct = productRepository.findById(outOfStockProduct.getId()).orElseThrow();
        assertThat(updatedProduct.getStockQuantity()).isEqualTo(2);
        assertThat(updatedProduct.getStatus()).isEqualTo(ProductStatus.ACTIVE);

        Coupon updatedCoupon = couponRepository.findById(coupon.getId()).orElseThrow();
        assertThat(updatedCoupon.getUsedCount()).isEqualTo(2);
    }
}
