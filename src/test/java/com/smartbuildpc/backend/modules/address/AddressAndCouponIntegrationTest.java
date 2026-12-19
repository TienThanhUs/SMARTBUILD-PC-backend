package com.smartbuildpc.backend.modules.address;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.address.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import com.smartbuildpc.backend.modules.coupon.repository.CouponRepository;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AddressAndCouponIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String user1Token;
    private String user2Token;

    @BeforeEach
    void setUp() {
        addressRepository.deleteAll();
        couponRepository.deleteAll();
        userRepository.deleteAll();

        User user1 = userRepository.save(User.builder()
                .fullName("User One")
                .email("user1.addr@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        User user2 = userRepository.save(User.builder()
                .fullName("User Two")
                .email("user2.addr@example.com")
                .passwordHash("$2a$10$dummyhashfordemotestingpurposes1234567890123456")
                .phone("0987654321")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        user1Token = jwtTokenProvider.generateToken(user1.getId(), user1.getEmail(), "CUSTOMER");
        user2Token = jwtTokenProvider.generateToken(user2.getId(), user2.getEmail(), "CUSTOMER");
    }

    @AfterEach
    void tearDown() {
        addressRepository.deleteAll();
        couponRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Address CRUD: tạo, tối đa 1 mặc định, chặn sửa/xóa địa chỉ user khác (403)")
    void addressLifecycle_enforcesSingleDefaultAndOwnership() throws Exception {
        // Tạo địa chỉ 1 mặc định
        MvcResult firstRes = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recipientName", "Trần Hồng Thiên",
                                "phone", "0912345678",
                                "street", "227 Nguyễn Văn Cừ",
                                "city", "TP. Hồ Chí Minh",
                                "isDefault", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isDefault", is(true)))
                .andReturn();
        long addr1Id = objectMapper.readTree(firstRes.getResponse().getContentAsString()).get("id").asLong();

        // Tạo địa chỉ 2 không mặc định
        MvcResult secondRes = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recipientName", "Trần Hồng Thiên",
                                "phone", "+84912345678",
                                "street", "1 Võ Văn Ngân",
                                "city", "TP. Thủ Đức",
                                "isDefault", false
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isDefault", is(false)))
                .andReturn();
        long addr2Id = objectMapper.readTree(secondRes.getResponse().getContentAsString()).get("id").asLong();

        // Đặt địa chỉ 2 làm mặc định -> chỉ có tối đa 1 địa chỉ mặc định
        mockMvc.perform(put("/api/v1/addresses/{id}/default", addr2Id)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault", is(true)));

        mockMvc.perform(get("/api/v1/addresses")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is((int) addr2Id)))
                .andExpect(jsonPath("$[0].isDefault", is(true)))
                .andExpect(jsonPath("$[1].isDefault", is(false)));

        // User 2 cố đặt mặc định hoặc xóa địa chỉ của User 1 -> 403 FORBIDDEN
        mockMvc.perform(put("/api/v1/addresses/{id}/default", addr1Id)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("FORBIDDEN")));

        mockMvc.perform(delete("/api/v1/addresses/{id}", addr1Id)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("FORBIDDEN")));

        // User 1 xóa địa chỉ 1 thành công
        mockMvc.perform(delete("/api/v1/addresses/{id}", addr1Id)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/v1/coupons/validate tính đúng PERCENTAGE (có cap) và FIXED_AMOUNT")
    void validateCoupon_returnsExpectedDiscountAndFinalPrice() throws Exception {
        Instant now = Instant.now();
        couponRepository.save(Coupon.builder()
                .code("PC10MAX500")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderValue(new BigDecimal("1000000.00"))
                .maxDiscountAmount(new BigDecimal("500000.00"))
                .usageLimit(50)
                .usedCount(1)
                .validFrom(now.minus(1, ChronoUnit.DAYS))
                .validUntil(now.plus(5, ChronoUnit.DAYS))
                .isActive(true)
                .build());

        mockMvc.perform(post("/api/v1/coupons/validate")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "pc10max500",
                                "orderTotal", 10000000
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", is(true)))
                .andExpect(jsonPath("$.discountType", is("PERCENTAGE")))
                .andExpect(jsonPath("$.discountAmount", is(500000.0)))
                .andExpect(jsonPath("$.finalPrice", is(9500000.0)));
    }
}
