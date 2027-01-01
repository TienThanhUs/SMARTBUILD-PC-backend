package com.smartbuildpc.backend.modules.review;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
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
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class ReviewStaffAdminBoundaryIntegrationTest extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    private User admin;
    private User staff;
    private User customer;
    private User otherCustomer;
    private String adminToken;
    private String staffToken;
    private String customerToken;
    private String otherCustomerToken;
    private Category category;
    private Product product;
    private Order deliveredOrder;
    private Coupon usedCoupon;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.builder()
                .fullName("Admin Boundary").email("admin.bnd@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0901110001").role(Role.ADMIN).isActive(true).build());
        staff = userRepository.save(User.builder()
                .fullName("Staff Boundary").email("staff.bnd@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0901110002").role(Role.STAFF).isActive(true).build());
        customer = userRepository.save(User.builder()
                .fullName("Customer Boundary").email("cust.bnd@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0901110003").role(Role.CUSTOMER).isActive(true).build());
        otherCustomer = userRepository.save(User.builder()
                .fullName("Other Boundary").email("other.bnd@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0901110004").role(Role.CUSTOMER).isActive(true).build());

        adminToken = jwtTokenProvider.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());
        staffToken = jwtTokenProvider.generateToken(staff.getId(), staff.getEmail(), staff.getRole().name());
        customerToken = jwtTokenProvider.generateToken(customer.getId(), customer.getEmail(), customer.getRole().name());
        otherCustomerToken = jwtTokenProvider.generateToken(otherCustomer.getId(), otherCustomer.getEmail(), otherCustomer.getRole().name());

        category = categoryRepository.findByCode("CPU")
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .code("CPU").name("CPU").description("Vi xử lý").build()));

        product = productRepository.save(Product.builder()
                .category(category)
                .name("Boundary CPU X")
                .brand("TestBrand")
                .price(new BigDecimal("4000000.00"))
                .stockQuantity(5)
                .status(ProductStatus.ACTIVE)
                .build());

        ShippingAddressSnapshot snap = ShippingAddressSnapshot.builder()
                .recipientName("Customer Boundary").phone("0901110003")
                .street("1 Nguyễn Huệ").ward("Bến Nghé").district("Quận 1").city("TP. Hồ Chí Minh")
                .build();

        deliveredOrder = orderRepository.save(Order.builder()
                .user(customer)
                .shippingAddressSnapshot(snap)
                .totalAmount(new BigDecimal("4000000.00"))
                .discountAmount(BigDecimal.ZERO)
                .finalPrice(new BigDecimal("4000000.00"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .status(OrderStatus.DELIVERED)
                .build());
        orderItemRepository.save(OrderItem.builder()
                .order(deliveredOrder)
                .product(product)
                .productNameSnapshot(product.getName())
                .unitPrice(product.getPrice())
                .quantity(1)
                .subtotal(product.getPrice())
                .build());

        usedCoupon = couponRepository.save(Coupon.builder()
                .code("USEDBND10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderValue(BigDecimal.ZERO)
                .usageLimit(10)
                .usedCount(1)
                .validFrom(Instant.now().minus(1, ChronoUnit.DAYS))
                .validUntil(Instant.now().plus(30, ChronoUnit.DAYS))
                .isActive(true)
                .build());
    }

    @Test
    @DisplayName("Swagger /v3/api-docs công khai và liệt kê đầy đủ endpoint Review, Staff, Admin")
    void openApiDocs_exposesAllReviewStaffAdminPaths() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode paths = objectMapper.readTree(json).get("paths");
        assertThat(paths.has("/api/v1/products/{productId}/reviews")).isTrue();
        assertThat(paths.has("/api/v1/products/{productId}/reviews/{reviewId}")).isTrue();
        assertThat(paths.has("/api/v1/staff/orders")).isTrue();
        assertThat(paths.has("/api/v1/staff/orders/{id}")).isTrue();
        assertThat(paths.has("/api/v1/staff/orders/{id}/status")).isTrue();
        assertThat(paths.has("/api/v1/staff/inventory")).isTrue();
        assertThat(paths.has("/api/v1/staff/inventory/{productId}/adjust")).isTrue();
        assertThat(paths.has("/api/v1/admin/categories")).isTrue();
        assertThat(paths.has("/api/v1/admin/categories/{id}")).isTrue();
        assertThat(paths.has("/api/v1/admin/products")).isTrue();
        assertThat(paths.has("/api/v1/admin/products/{id}")).isTrue();
        assertThat(paths.has("/api/v1/admin/coupons")).isTrue();
        assertThat(paths.has("/api/v1/admin/coupons/{id}")).isTrue();
        assertThat(paths.has("/api/v1/admin/coupons/{id}/status")).isTrue();
        assertThat(paths.has("/api/v1/admin/users")).isTrue();
        assertThat(paths.has("/api/v1/admin/users/{id}/role")).isTrue();
        assertThat(paths.has("/api/v1/admin/users/{id}/status")).isTrue();
        assertThat(paths.has("/api/v1/admin/dashboard/revenue")).isTrue();
    }

    @Test
    @DisplayName("400 / 404 / 405 / 415: Không trả lỗi 500 khi truyền JSON lỗi, sai kiểu path, sai method, sai content-type, rating/filter/sort biên")
    void malformedAndProtocolErrors_neverReturn500() throws Exception {
        // Malformed JSON -> 400
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VALIDATION_ERROR")));

        // Wrong content type -> 415
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode", is("UNSUPPORTED_MEDIA_TYPE")));

        // Wrong HTTP method -> 405
        mockMvc.perform(delete("/api/v1/staff/orders")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errorCode", is("METHOD_NOT_ALLOWED")));

        // Wrong path variable type -> 400
        mockMvc.perform(get("/api/v1/staff/orders/not-a-number")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VALIDATION_ERROR")));

        // Invalid date format -> 400
        mockMvc.perform(get("/api/v1/admin/dashboard/revenue")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("from", "2026-99-99"))
                .andExpect(status().isBadRequest());

        // Invalid groupBy -> 400
        mockMvc.perform(get("/api/v1/admin/dashboard/revenue")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("groupBy", "YEAR"))
                .andExpect(status().isBadRequest());

        // Invalid rating filter -> 400
        mockMvc.perform(get("/api/v1/products/{id}/reviews", product.getId())
                        .param("rating", "0"))
                .andExpect(status().isBadRequest());

        // Unknown sortBy falls back safely -> 200 (not 500)
        mockMvc.perform(get("/api/v1/staff/orders")
                        .header("Authorization", "Bearer " + staffToken)
                        .param("sortBy", "nonExistentField")
                        .param("page", "-5")
                        .param("size", "999"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("sortBy", "passwordHash")
                        .param("sortDir", "invalid"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/coupons")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("sortBy", "badField"))
                .andExpect(status().isOk());

        // Price numeric overflow (NUMERIC(15,2)) -> 400 instead of 409/500
        mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", category.getId(),
                                "name", "Overflow Product",
                                "price", new BigDecimal("999999999999999.00"),
                                "stockQuantity", 1
                        ))))
                .andExpect(status().isBadRequest());

        // Non-existent resources -> 404
        mockMvc.perform(get("/api/v1/staff/orders/999999")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/admin/products/999999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/admin/users/999999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/admin/coupons/999999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("401 / 403 / 409: Đầy đủ ca biên quyền truy cập và xung đột dữ liệu trên Review, Staff, Admin")
    void authAndConflictEdgeCases() throws Exception {
        // 401 unauthenticated
        mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());

        // 403 cross-role & cross-user
        mockMvc.perform(get("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/staff/inventory/{id}/adjust", product.getId())
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("change", 1, "reason", "Hack"))))
                .andExpect(status().isForbidden());

        // Review created by owner -> other user cannot update/delete (403)
        String revJson = mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", deliveredOrder.getId(), "rating", 5, "comment", "Chuẩn"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long reviewId = objectMapper.readTree(revJson).get("id").asLong();

        mockMvc.perform(put("/api/v1/products/{pid}/reviews/{rid}", product.getId(), reviewId)
                        .header("Authorization", "Bearer " + otherCustomerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 1, "comment", "Phá"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/products/{pid}/reviews/{rid}", product.getId(), reviewId)
                        .header("Authorization", "Bearer " + otherCustomerToken))
                .andExpect(status().isForbidden());

        // Duplicate category code -> 409
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "cpu", "name", "CPU dup"))))
                .andExpect(status().isConflict());

        // Duplicate coupon code -> 409
        mockMvc.perform(post("/api/v1/admin/coupons")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "usedbnd10",
                                "discountType", "FIXED_AMOUNT",
                                "discountValue", 100000,
                                "usageLimit", 5,
                                "validFrom", Instant.now().toString(),
                                "validUntil", Instant.now().plus(5, ChronoUnit.DAYS).toString()
                        ))))
                .andExpect(status().isConflict());

        // Delete used coupon -> 409
        mockMvc.perform(delete("/api/v1/admin/coupons/{id}", usedCoupon.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Duplicate user email (different case) -> 409
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dup Admin",
                                "email", "ADMIN.BND@EXAMPLE.COM",
                                "password", "Strong@123",
                                "role", "STAFF"
                        ))))
                .andExpect(status().isConflict());

        // Admin self-lock and self-demote -> 409
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", admin.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isActive", false))))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", admin.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "STAFF"))))
                .andExpect(status().isConflict());

        // Invalid status on DELIVERED order -> 409
        mockMvc.perform(patch("/api/v1/staff/orders/{id}/status", deliveredOrder.getId())
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ASSEMBLING"))))
                .andExpect(status().isConflict());
    }
}
