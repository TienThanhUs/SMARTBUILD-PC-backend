package com.smartbuildpc.backend.modules.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.repository.CartRepository;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void cleanUp() {
        cartRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Happy: Đăng nhập thành công trả về 200 với token, role và userInfo (không lộ passwordHash)")
    void given_validCredentials_whenLogin_thenReturns200WithJwtAndUserInfo() throws Exception {
        User saved = userRepository.save(User.builder()
                .fullName("Nguyễn Văn A")
                .email("login.happy@example.com")
                .passwordHash(passwordEncoder.encode("SecureP@ss123"))
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        Map<String, Object> request = Map.of(
                "email", "  LOGIN.HAPPY@EXAMPLE.COM ",
                "password", "SecureP@ss123"
        );

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.role", is("CUSTOMER")))
                .andExpect(jsonPath("$.userInfo.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.userInfo.email", is("login.happy@example.com")))
                .andExpect(jsonPath("$.userInfo.fullName", is("Nguyễn Văn A")))
                .andExpect(jsonPath("$.userInfo.passwordHash").doesNotExist())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.get("token").asText();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUserIdFromToken(token)).isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("Lỗi: Sai mật khẩu trả về 401 UNAUTHORIZED")
    void given_wrongPassword_whenLogin_thenReturns401() throws Exception {
        userRepository.save(User.builder()
                .fullName("Nguyễn Văn B")
                .email("login.wrong@example.com")
                .passwordHash(passwordEncoder.encode("SecureP@ss123"))
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build());

        Map<String, Object> request = Map.of(
                "email", "login.wrong@example.com",
                "password", "WrongPass123"
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("UNAUTHORIZED")))
                .andExpect(jsonPath("$.message", is("Email hoặc mật khẩu không đúng")));
    }

    @Test
    @DisplayName("Lỗi: Tài khoản bị khóa và đúng mật khẩu trả về 403 FORBIDDEN")
    void given_lockedAccountWithValidPassword_whenLogin_thenReturns403() throws Exception {
        userRepository.save(User.builder()
                .fullName("Tài khoản khóa")
                .email("login.locked@example.com")
                .passwordHash(passwordEncoder.encode("SecureP@ss123"))
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(false)
                .build());

        Map<String, Object> request = Map.of(
                "email", "login.locked@example.com",
                "password", "SecureP@ss123"
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode", is("FORBIDDEN")));
    }

    @Test
    @DisplayName("Lỗi: Tài khoản bị khóa nhưng sai mật khẩu vẫn trả về 401 UNAUTHORIZED")
    void given_lockedAccountWithWrongPassword_whenLogin_thenReturns401() throws Exception {
        userRepository.save(User.builder()
                .fullName("Tài khoản khóa")
                .email("login.locked2@example.com")
                .passwordHash(passwordEncoder.encode("SecureP@ss123"))
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(false)
                .build());

        Map<String, Object> request = Map.of(
                "email", "login.locked2@example.com",
                "password", "WrongPass123"
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode", is("UNAUTHORIZED")));
    }

    @Test
    @DisplayName("Lỗi: Dữ liệu đầu vào sai định dạng trả về 400 VALIDATION_ERROR")
    void given_invalidInput_whenLogin_thenReturns400() throws Exception {
        Map<String, Object> request = Map.of(
                "email", "not-an-email",
                "password", ""
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VALIDATION_ERROR")));
    }
}
