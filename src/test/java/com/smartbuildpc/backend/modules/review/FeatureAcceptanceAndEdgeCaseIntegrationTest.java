package com.smartbuildpc.backend.modules.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.entity.ShippingAddressSnapshot;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.review.repository.ReviewRepository;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiểm thử chấp nhận theo tính năng (US-04, US-05, US-06, US-07) và các trường hợp biên.
 */
class FeatureAcceptanceAndEdgeCaseIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User customerA;
    private User customerB;
    private User staff;
    private User admin;
    private String tokenA;
    private String tokenB;
    private String tokenStaff;
    private String tokenAdmin;
    private Category category;
    private Product product;

    @BeforeEach
    void setUp() {
        customerA = createUser("edge.a@example.com", Role.CUSTOMER);
        customerB = createUser("edge.b@example.com", Role.CUSTOMER);
        staff = createUser("edge.staff@example.com", Role.STAFF);
        admin = createUser("edge.admin@example.com", Role.ADMIN);

        tokenA = jwtTokenProvider.generateToken(customerA.getId(), customerA.getEmail(), Role.CUSTOMER.name());
        tokenB = jwtTokenProvider.generateToken(customerB.getId(), customerB.getEmail(), Role.CUSTOMER.name());
        tokenStaff = jwtTokenProvider.generateToken(staff.getId(), staff.getEmail(), Role.STAFF.name());
        tokenAdmin = jwtTokenProvider.generateToken(admin.getId(), admin.getEmail(), Role.ADMIN.name());

        String uniqueCode = "EDGE_" + System.nanoTime();
        category = categoryRepository.save(Category.builder().code(uniqueCode).name("Edge Category " + uniqueCode).build());

        product = productRepository.save(Product.builder()
                .category(category)
                .name("Edge Case CPU")
                .price(new BigDecimal("3000000"))
                .stockQuantity(5)
                .status(ProductStatus.ACTIVE)
                .build());
    }

    private User createUser(String email, Role role) {
        return userRepository.findByEmail(email).orElseGet(() ->
                userRepository.save(User.builder()
                        .fullName("Test " + role.name())
                        .email(email)
                        .passwordHash(passwordEncoder.encode("Password@123"))
                        .phone("0912345678")
                        .role(role)
                        .isActive(true)
                        .build()));
    }

    private Order createOrder(User owner, OrderStatus status, int qty) {
        Order order = orderRepository.save(Order.builder()
                .user(owner)
                .shippingAddressSnapshot(ShippingAddressSnapshot.builder()
                        .recipientName(owner.getFullName())
                        .phone("0912345678")
                        .street("227 Nguyễn Văn Cừ")
                        .city("TP.HCM")
                        .build())
                .totalAmount(new BigDecimal("3000000").multiply(BigDecimal.valueOf(qty)))
                .discountAmount(BigDecimal.ZERO)
                .finalPrice(new BigDecimal("3000000").multiply(BigDecimal.valueOf(qty)))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .status(status)
                .build());

        orderItemRepository.save(OrderItem.builder()
                .order(order)
                .product(product)
                .productNameSnapshot(product.getName())
                .unitPrice(product.getPrice())
                .quantity(qty)
                .subtotal(product.getPrice().multiply(BigDecimal.valueOf(qty)))
                .build());

        return order;
    }

    @Test
    @DisplayName("US-06 Biên: Không cho đánh giá khi đơn chưa hoàn thành, đánh giá trùng, sai rating hoặc IDOR")
    void review_edgeCases_shouldBeRejected() throws Exception {
        Order pendingOrder = createOrder(customerA, OrderStatus.PENDING, 1);
        Order deliveredOrder = createOrder(customerA, OrderStatus.DELIVERED, 1);

        // 1. Đơn đang PENDING -> không được đánh giá (400)
        mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", pendingOrder.getId(),
                                "rating", 5,
                                "comment", "Chưa nhận hàng"
                        ))))
                .andExpect(status().isBadRequest());

        // 2. Rating ngoài [1..5] -> 400
        mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", deliveredOrder.getId(),
                                "rating", 6,
                                "comment", "Quá 5 sao"
                        ))))
                .andExpect(status().isBadRequest());

        // 3. IDOR: Customer B dùng orderId của Customer A -> 403
        mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", deliveredOrder.getId(),
                                "rating", 5,
                                "comment", "Đánh giá hộ"
                        ))))
                .andExpect(status().isForbidden());

        // 4. Đánh giá hợp lệ lần 1 -> 201, lần 2 trùng lặp -> 409
        mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", deliveredOrder.getId(),
                                "rating", 5,
                                "comment", "Sản phẩm tốt"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", deliveredOrder.getId(),
                                "rating", 4,
                                "comment", "Đánh giá lại"
                        ))))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("US-04 Biên: Chặn nhảy cóc trạng thái, hoàn kho khi hủy đơn PENDING, chặn tồn kho âm")
    void staffOrderAndInventory_edgeCases() throws Exception {
        Order pendingOrder = createOrder(customerA, OrderStatus.PENDING, 2);

        // 1. Nhảy cóc PENDING -> DELIVERED -> bị chặn (4xx)
        mockMvc.perform(patch("/api/v1/staff/orders/{id}/status", pendingOrder.getId())
                        .header("Authorization", "Bearer " + tokenStaff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DELIVERED"))))
                .andExpect(status().is4xxClientError());

        // 2. Hủy đơn PENDING -> hoàn lại 2 tồn kho (5 -> 7)
        mockMvc.perform(patch("/api/v1/staff/orders/{id}/status", pendingOrder.getId())
                        .header("Authorization", "Bearer " + tokenStaff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "CANCELLED"))))
                .andExpect(status().isOk());

        Product updated = productRepository.findById(product.getId()).orElseThrow();
        assertThat(updated.getStockQuantity()).isEqualTo(7);

        // 3. Trừ tồn kho vượt quá số lượng hiện có (-10 khi còn 7) -> 400/409, tồn kho không âm
        mockMvc.perform(post("/api/v1/staff/inventory/{id}/adjust", product.getId())
                        .header("Authorization", "Bearer " + tokenStaff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "change", -10,
                                "reason", "Kiểm kê âm"
                        ))))
                .andExpect(status().is4xxClientError());

        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualTo(7);
    }

    @Test
    @DisplayName("US-05 & US-07 Biên: RBAC chặn Staff/Customer vào Admin, chặn Coupon ngày ngược & xóa Category đang có SP")
    void admin_rbacAndEdgeCases() throws Exception {
        // 1. Staff không được gọi Admin API -> 403
        mockMvc.perform(get("/api/v1/admin/dashboard/revenue")
                        .header("Authorization", "Bearer " + tokenStaff))
                .andExpect(status().isForbidden());

        // 2. Dashboard from > to -> 400
        mockMvc.perform(get("/api/v1/admin/dashboard/revenue")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("from", "2026-12-31")
                        .param("to", "2026-12-01"))
                .andExpect(status().isBadRequest());

        // 3. Coupon validUntil < validFrom -> 400
        Instant now = Instant.now();
        mockMvc.perform(post("/api/v1/admin/coupons")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "INVALIDDATE",
                                "discountType", "PERCENTAGE",
                                "discountValue", 10,
                                "usageLimit", 10,
                                "validFrom", now.plus(5, ChronoUnit.DAYS).toString(),
                                "validUntil", now.plus(1, ChronoUnit.DAYS).toString()
                        ))))
                .andExpect(status().isBadRequest());

        // 4. Xóa category đang có product -> 409 CONFLICT
        mockMvc.perform(delete("/api/v1/admin/categories/{id}", category.getId())
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isConflict());
    }
}
