package com.smartbuildpc.backend.modules.auth;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Address;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.repository.CartRepository;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserProfileIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void cleanUp() {
        addressRepository.deleteAll();
        cartRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Happy: Xem profile trả về 200 kèm userProfile và đúng addressList của user đang đăng nhập")
    void given_validToken_whenGetProfile_thenReturns200WithOwnAddresses() throws Exception {
        User userA = userRepository.save(User.builder()
                .fullName("Người dùng A")
                .email("profile.a@example.com")
                .passwordHash(passwordEncoder.encode("SecureP@ss123"))
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        User userB = userRepository.save(User.builder()
                .fullName("Người dùng B")
                .email("profile.b@example.com")
                .passwordHash(passwordEncoder.encode("SecureP@ss123"))
                .phone("0987654321")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        addressRepository.save(Address.builder()
                .user(userA)
                .recipientName("Người dùng A")
                .phone("0912345678")
                .street("227 Nguyễn Văn Cừ")
                .ward("Phường 4")
                .district("Quận 5")
                .city("TP.HCM")
                .isDefault(true)
                .build());

        addressRepository.save(Address.builder()
                .user(userB)
                .recipientName("Người dùng B")
                .phone("0987654321")
                .street("1 Võ Văn Ngân")
                .city("TP. Thủ Đức")
                .isDefault(true)
                .build());

        String tokenA = jwtTokenProvider.generateToken(userA.getId(), userA.getEmail(), userA.getRole().name());

        mockMvc.perform(get("/api/v1/users/profile")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userProfile.id", is(userA.getId().intValue())))
                .andExpect(jsonPath("$.userProfile.email", is("profile.a@example.com")))
                .andExpect(jsonPath("$.userProfile.role", is("CUSTOMER")))
                .andExpect(jsonPath("$.userProfile.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.addressList", hasSize(1)))
                .andExpect(jsonPath("$.addressList[0].street", is("227 Nguyễn Văn Cừ")));
    }

    @Test
    @DisplayName("Lỗi: Không có token trả về 401 UNAUTHORIZED")
    void given_noToken_whenGetProfile_thenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("UNAUTHORIZED")));
    }

    @Test
    @DisplayName("Lỗi: Token sai hoặc giả mạo trả về 401 UNAUTHORIZED")
    void given_invalidToken_whenGetProfile_thenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/profile")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("UNAUTHORIZED")));
    }
}
