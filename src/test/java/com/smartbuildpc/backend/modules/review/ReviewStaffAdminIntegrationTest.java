package com.smartbuildpc.backend.modules.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class ReviewStaffAdminIntegrationTest extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    private String customerToken;
    private String staffToken;
    private String adminToken;
    private Product product;
    private Order pendingOrder;
    private Order deliveredOrder;

    @BeforeEach
    void setUp() {
        User customer = userRepository.save(User.builder()
                .fullName("Khách Test")
                .email("customer.rsa@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0909111222")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());
        User staff = userRepository.save(User.builder()
                .fullName("Nhân viên Test")
                .email("staff.rsa@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0909333444")
                .role(Role.STAFF)
                .isActive(true)
                .build());
        User admin = userRepository.save(User.builder()
                .fullName("Admin Test")
                .email("admin.rsa@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0909555666")
                .role(Role.ADMIN)
                .isActive(true)
                .build());

        customerToken = jwtTokenProvider.generateToken(customer.getId(), customer.getEmail(), customer.getRole().name());
        staffToken = jwtTokenProvider.generateToken(staff.getId(), staff.getEmail(), staff.getRole().name());
        adminToken = jwtTokenProvider.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());

        Category category = categoryRepository.findByCode("CPU")
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .code("CPU").name("CPU").description("Vi xử lý").build()));

        product = productRepository.save(Product.builder()
                .category(category)
                .name("Test CPU Ultra")
                .brand("TestBrand")
                .price(new BigDecimal("5000000.00"))
                .stockQuantity(3)
                .status(ProductStatus.ACTIVE)
                .build());

        ShippingAddressSnapshot snapshot = ShippingAddressSnapshot.builder()
                .recipientName("Khách Test")
                .phone("0909111222")
                .street("123 Lê Lợi")
                .ward("Bến Nghé")
                .district("Quận 1")
                .city("TP. Hồ Chí Minh")
                .build();

        pendingOrder = orderRepository.save(Order.builder()
                .user(customer)
                .shippingAddressSnapshot(snapshot)
                .totalAmount(new BigDecimal("5000000.00"))
                .discountAmount(BigDecimal.ZERO)
                .finalPrice(new BigDecimal("5000000.00"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.UNPAID)
                .status(OrderStatus.PENDING)
                .build());
        orderItemRepository.save(OrderItem.builder()
                .order(pendingOrder)
                .product(product)
                .productNameSnapshot(product.getName())
                .unitPrice(product.getPrice())
                .quantity(1)
                .subtotal(product.getPrice())
                .build());

        deliveredOrder = orderRepository.save(Order.builder()
                .user(customer)
                .shippingAddressSnapshot(snapshot)
                .totalAmount(new BigDecimal("10000000.00"))
                .discountAmount(BigDecimal.ZERO)
                .finalPrice(new BigDecimal("10000000.00"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .status(OrderStatus.DELIVERED)
                .build());
        orderItemRepository.save(OrderItem.builder()
                .order(deliveredOrder)
                .product(product)
                .productNameSnapshot(product.getName())
                .unitPrice(product.getPrice())
                .quantity(2)
                .subtotal(new BigDecimal("10000000.00"))
                .build());
    }

    @Test
    @DisplayName("RBAC: Customer bị 403 khi gọi Staff/Admin; Staff bị 403 khi gọi Admin")
    void rbac_enforcesRolesStrictly() throws Exception {
        mockMvc.perform(get("/api/v1/staff/orders"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/staff/orders").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/dashboard/revenue").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/staff/orders").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/staff/orders").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Review flow: tạo, xem công khai, sửa, xóa đánh giá cho đơn DELIVERED")
    void reviewCrud_fullFlow() throws Exception {
        String createBody = objectMapper.writeValueAsString(Map.of(
                "orderId", deliveredOrder.getId(),
                "rating", 5,
                "comment", "Hiệu năng vượt mong đợi"
        ));

        String responseJson = mockMvc.perform(post("/api/v1/products/{id}/reviews", product.getId())
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating", is(5)))
                .andExpect(jsonPath("$.orderId", is(deliveredOrder.getId().intValue())))
                .andReturn().getResponse().getContentAsString();

        Long reviewId = objectMapper.readTree(responseJson).get("id").asLong();

        mockMvc.perform(get("/api/v1/products/{id}/reviews", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating", is(5.0)))
                .andExpect(jsonPath("$.totalReviews", is(1)))
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(put("/api/v1/products/{id}/reviews/{rid}", product.getId(), reviewId)
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 4, "comment", "Ổn định"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating", is(4)));

        mockMvc.perform(delete("/api/v1/products/{id}/reviews/{rid}", product.getId(), reviewId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Staff flow: xem đơn, cập nhật trạng thái và điều chỉnh tồn kho")
    void staff_orderAndInventoryFlow() throws Exception {
        mockMvc.perform(get("/api/v1/staff/orders")
                        .header("Authorization", "Bearer " + staffToken)
                        .param("status", "CHO_XAC_NHAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].orderId", is(pendingOrder.getId().intValue())));

        mockMvc.perform(patch("/api/v1/staff/orders/{id}/status", pendingOrder.getId())
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ASSEMBLING"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ASSEMBLING")));

        mockMvc.perform(patch("/api/v1/staff/orders/{id}/status", pendingOrder.getId())
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DA_GIAO"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DELIVERED")))
                .andExpect(jsonPath("$.paymentStatus", is("PAID")));

        mockMvc.perform(post("/api/v1/staff/inventory/{pid}/adjust", product.getId())
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("change", -3, "reason", "Xuất bán"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(0)))
                .andExpect(jsonPath("$.status", is("OUT_OF_STOCK")));
    }

    @Test
    @DisplayName("Admin flow: quản lý category, coupon, product, user và thống kê doanh thu")
    void admin_managementAndDashboardFlow() throws Exception {
        String catJson = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "MONITOR_TEST",
                                "name", "Màn hình test",
                                "description", "Test category"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long catId = objectMapper.readTree(catJson).get("id").asLong();

        mockMvc.perform(post("/api/v1/admin/coupons")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "ADMINTEST15",
                                "discountType", DiscountType.PERCENTAGE.name(),
                                "discountValue", 15,
                                "minOrderValue", 1000000,
                                "maxDiscountAmount", 500000,
                                "usageLimit", 20,
                                "validFrom", Instant.now().minus(1, ChronoUnit.DAYS).toString(),
                                "validUntil", Instant.now().plus(30, ChronoUnit.DAYS).toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code", is("ADMINTEST15")));

        LocalDate today = LocalDate.now();
        mockMvc.perform(get("/api/v1/admin/dashboard/revenue")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("from", today.minusDays(7).toString())
                        .param("to", today.toString())
                        .param("groupBy", "DAY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrders", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.completedOrders", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.topProducts", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(delete("/api/v1/admin/categories/{id}", catId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }
}
