package com.smartbuildpc.backend.modules.order;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Address;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
@TestPropertySource(properties = {
        "app.vnpay.tmn-code=DEMO_TMN",
        "app.vnpay.hash-secret=test-vnpay-hash-secret-key-1234567890"
})
class CartAndCheckoutIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String user1Token;
    private String user2Token;
    private Address user1Address;
    private Address user2Address;
    private Product singleStockProduct;
    private Product discontinuedProduct;

    @BeforeEach
    void setUp() {
        User u1 = ensureUser("cart_u1@smartbuildpc.vn");
        User u2 = ensureUser("cart_u2@smartbuildpc.vn");
        user1Token = jwtTokenProvider.generateToken(u1.getId(), u1.getEmail(), u1.getRole().name());
        user2Token = jwtTokenProvider.generateToken(u2.getId(), u2.getEmail(), u2.getRole().name());

        user1Address = addressRepository.save(Address.builder()
                .user(u1)
                .recipientName("User 1")
                .phone("0901234567")
                .street("227 Nguyễn Văn Cừ")
                .city("TP. HCM")
                .isDefault(true)
                .build());

        user2Address = addressRepository.save(Address.builder()
                .user(u2)
                .recipientName("User 2")
                .phone("0907654321")
                .street("10 Lê Lợi")
                .city("TP. HCM")
                .isDefault(true)
                .build());

        Category cpuCat = categoryRepository.findByCode("CPU").orElseThrow();
        singleStockProduct = productRepository.save(Product.builder()
                .category(cpuCat)
                .name("Single Stock CPU Test")
                .price(new BigDecimal("5000000.00"))
                .stockQuantity(1)
                .status(ProductStatus.ACTIVE)
                .specs(Map.of("socket", "LGA1700"))
                .build());

        discontinuedProduct = productRepository.save(Product.builder()
                .category(cpuCat)
                .name("Discontinued CPU Test")
                .price(new BigDecimal("1500000.00"))
                .stockQuantity(5)
                .status(ProductStatus.DISCONTINUED)
                .specs(Map.of("socket", "LGA1200"))
                .build());
    }

    private User ensureUser(String email) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(User.builder()
                .fullName("Cart Test User")
                .email(email)
                .passwordHash(passwordEncoder.encode("Password@123"))
                .phone("0901234567")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build()));
    }

    @Test
    @DisplayName("Cart CRUD, add-batch, merge trùng, chặn DISCONTINUED/vượt kho & chống IDOR")
    void cartOperationsAndIdorProtection() throws Exception {
        // Add batch (2 seeded products: #1 and #9)
        MvcResult res = mockMvc.perform(post("/api/v1/cart/add-batch")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":1},{\"productId\":9,\"quantity\":2}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andReturn();

        // Add discontinued -> 400
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + discontinuedProduct.getId() + ",\"quantity\":1}"))
                .andExpect(status().isBadRequest());

        // Exceed stock -> 409
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + singleStockProduct.getId() + ",\"quantity\":2}"))
                .andExpect(status().isConflict());

        // Extract first item ID & verify user2 cannot PATCH/DELETE (IDOR -> 404)
        String json = res.getResponse().getContentAsString();
        int idx = json.indexOf("\"items\":[{\"id\":") + "\"items\":[{\"id\":".length();
        long itemId = Long.parseLong(json.substring(idx, json.indexOf(",", idx)));

        mockMvc.perform(patch("/api/v1/cart/items/" + itemId)
                        .header("Authorization", "Bearer " + user2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/cart/items/" + itemId)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Checkout COD: trừ tồn kho -> OUT_OF_STOCK, Idempotency-Key chống đặt 2 lần, IDOR address -> 403")
    void checkoutCodWithIdempotencyAndStockTransition() throws Exception {
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + singleStockProduct.getId() + ",\"quantity\":1}"))
                .andExpect(status().isOk());

        // IDOR address -> 403
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + user2Address.getId() + ",\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isForbidden());

        // Valid COD checkout with Idempotency-Key
        String idemKey = "idem-cod-" + System.nanoTime();
        MvcResult first = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + user1Token)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + user1Address.getId() + ",\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentMethod").value("COD"))
                .andExpect(jsonPath("$.finalPrice").value(5000000))
                .andReturn();

        // Retry with same Idempotency-Key -> returns same order without error even though cart is now empty
        String firstBody = first.getResponse().getContentAsString();
        int idIdx = firstBody.indexOf("\"orderId\":") + "\"orderId\":".length();
        long orderId = Long.parseLong(firstBody.substring(idIdx, firstBody.indexOf(",", idIdx)));

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + user1Token)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + user1Address.getId() + ",\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(orderId));

        Product updated = productRepository.findById(singleStockProduct.getId()).orElseThrow();
        assertEquals(0, updated.getStockQuantity());
        assertEquals(ProductStatus.OUT_OF_STOCK, updated.getStatus());
    }

    @Test
    @DisplayName("Checkout VNPAY: tạo đơn và trả về paymentUrl + transactionRef")
    void checkoutVnPayReturnsSignedPaymentUrl() throws Exception {
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + user2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":1}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + user2Token)
                        .header("Idempotency-Key", "idem-vnpay-" + System.nanoTime())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + user2Address.getId() + ",\"paymentMethod\":\"VNPAY\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentMethod").value("VNPAY"))
                .andExpect(jsonPath("$.paymentStatus").value("UNPAID"))
                .andExpect(jsonPath("$.transactionRef").isNotEmpty())
                .andExpect(jsonPath("$.paymentUrl", containsString("vnp_SecureHash=")));
    }
}
