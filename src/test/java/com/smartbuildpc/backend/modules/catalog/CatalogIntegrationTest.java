package com.smartbuildpc.backend.modules.catalog;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.catalog.entity.Category;
import com.smartbuildpc.backend.modules.catalog.entity.Product;
import com.smartbuildpc.backend.modules.catalog.entity.ProductStatus;
import com.smartbuildpc.backend.modules.catalog.entity.Review;
import com.smartbuildpc.backend.modules.catalog.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ProductRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ReviewRepository;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.entity.ShippingAddressSnapshot;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private UserRepository userRepository;

    private Product activeCpu;
    private Product outOfStockGpu;
    private Product discontinuedCpu;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        Category cpuCat = categoryRepository.save(Category.builder()
                .code("CPU")
                .name("Bộ vi xử lý")
                .description("CPU máy tính")
                .build());

        Category gpuCat = categoryRepository.save(Category.builder()
                .code("GPU")
                .name("Card đồ họa")
                .description("VGA rời")
                .build());

        activeCpu = productRepository.save(Product.builder()
                .category(cpuCat)
                .name("AMD Ryzen 7 7800X3D")
                .brand("AMD")
                .price(new BigDecimal("10500000.00"))
                .stockQuantity(12)
                .status(ProductStatus.ACTIVE)
                .color("Black")
                .specs(Map.of("socket", "AM5", "cores", 8, "tdp", 120))
                .build());

        outOfStockGpu = productRepository.save(Product.builder()
                .category(gpuCat)
                .name("ASUS ROG Strix RTX 4080 White")
                .brand("ASUS")
                .price(new BigDecimal("32000000.00"))
                .stockQuantity(0)
                .status(ProductStatus.OUT_OF_STOCK)
                .color("White")
                .specs(Map.of("vram", "16GB", "tdp", 320))
                .build());

        discontinuedCpu = productRepository.save(Product.builder()
                .category(cpuCat)
                .name("Intel Core i5-10400F Old")
                .brand("Intel")
                .price(new BigDecimal("2500000.00"))
                .stockQuantity(0)
                .status(ProductStatus.DISCONTINUED)
                .color("Black")
                .specs(Map.of("socket", "LGA1200"))
                .build());

        User reviewer = userRepository.save(User.builder()
                .fullName("Nguyễn Reviewer")
                .email("reviewer@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        Order deliveredOrder = orderRepository.save(Order.builder()
                .user(reviewer)
                .shippingAddressSnapshot(ShippingAddressSnapshot.builder()
                        .recipientName("Nguyễn Reviewer")
                        .phone("0912345678")
                        .street("123 Lê Lợi")
                        .city("HCM")
                        .build())
                .totalAmount(new BigDecimal("10500000.00"))
                .discountAmount(BigDecimal.ZERO)
                .finalPrice(new BigDecimal("10500000.00"))
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PAID)
                .status(OrderStatus.DELIVERED)
                .build());

        reviewRepository.save(Review.builder()
                .product(activeCpu)
                .user(reviewer)
                .order(deliveredOrder)
                .rating(5)
                .comment("Hiệu năng gaming cực đỉnh!")
                .build());
    }

    @AfterEach
    void tearDown() {
        reviewRepository.deleteAll();
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("GET /api/v1/categories là public và trả đủ danh mục")
    void getCategories_returnsAllCategoriesWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].code", hasItem("CPU")))
                .andExpect(jsonPath("$[*].code", hasItem("GPU")));
    }

    @Test
    @DisplayName("GET /api/v1/products ẩn DISCONTINUED, giữ OUT_OF_STOCK, hỗ trợ lọc và trả avgRating")
    void getProducts_filtersAndHidesDiscontinued() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.content[*].name", hasItem("AMD Ryzen 7 7800X3D")))
                .andExpect(jsonPath("$.content[*].name", hasItem("ASUS ROG Strix RTX 4080 White")))
                .andExpect(jsonPath("$.content[*].name", not(hasItem("Intel Core i5-10400F Old"))));

        // Lọc theo categoryCode, q, minPrice, maxPrice, color
        mockMvc.perform(get("/api/v1/products")
                        .param("categoryCode", "CPU")
                        .param("q", "Ryzen")
                        .param("minPrice", "9000000")
                        .param("maxPrice", "12000000")
                        .param("color", "black"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].id", is(activeCpu.getId().intValue())))
                .andExpect(jsonPath("$.content[0].avgRating", is(5.0)))
                .andExpect(jsonPath("$.content[0].reviewCount", is(1)));
    }

    @Test
    @DisplayName("GET /api/v1/products/{id} và /{id}/reviews trả đầy đủ specs JSONB và đánh giá")
    void getProductDetailAndReviews_returnsSpecsAndReviews() throws Exception {
        mockMvc.perform(get("/api/v1/products/{id}", activeCpu.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(activeCpu.getId().intValue())))
                .andExpect(jsonPath("$.specs.socket", is("AM5")))
                .andExpect(jsonPath("$.stockQuantity", is(12)))
                .andExpect(jsonPath("$.status", is("ACTIVE")))
                .andExpect(jsonPath("$.avgRating", is(5.0)))
                .andExpect(jsonPath("$.reviewCount", is(1)));

        mockMvc.perform(get("/api/v1/products/{id}/reviews", activeCpu.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].userName", is("Nguyễn Reviewer")))
                .andExpect(jsonPath("$.content[0].rating", is(5)));
    }
}
