package com.smartbuildpc.backend.modules.payment;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.payment.entity.PaymentTransaction;
import com.smartbuildpc.backend.modules.payment.entity.PaymentTransactionStatus;
import com.smartbuildpc.backend.modules.payment.repository.PaymentTransactionRepository;
import com.smartbuildpc.backend.modules.payment.service.PaymentService;
import com.smartbuildpc.backend.modules.payment.service.VnPaySignatureUtil;
import com.smartbuildpc.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.TreeMap;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {
        "app.vnpay.tmn-code=DEMO_TMN",
        "app.vnpay.hash-secret=test-vnpay-hash-secret-key-1234567890",
        "app.vnpay.timeout-minutes=30"
})
class PaymentIntegrationTest extends AbstractIntegrationTest {

    private static final String HASH_SECRET = "test-vnpay-hash-secret-key-1234567890";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    @Autowired
    private PaymentService paymentService;

    private User customer;
    private User otherCustomer;
    private String customerToken;
    private String otherToken;

    @BeforeEach
    void setupUsers() {
        customer = ensureUser("vnpay_cust@smartbuildpc.vn", Role.CUSTOMER);
        otherCustomer = ensureUser("vnpay_other@smartbuildpc.vn", Role.CUSTOMER);
        customerToken = jwtTokenProvider.generateToken(customer.getId(), customer.getEmail(), customer.getRole().name());
        otherToken = jwtTokenProvider.generateToken(otherCustomer.getId(), otherCustomer.getEmail(), otherCustomer.getRole().name());
    }

    private User ensureUser(String email, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(
                User.builder()
                        .fullName("Test User")
                        .email(email)
                        .passwordHash(passwordEncoder.encode("Password@123"))
                        .phone("0901234567")
                        .role(role)
                        .isActive(true)
                        .build()
        ));
    }

    private Long insertTestOrder(Long userId, BigDecimal finalPrice, Instant createdAt) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO orders (user_id, shipping_address_snapshot, total_amount, discount_amount, final_price,
                                    payment_method, payment_status, status, created_at)
                VALUES (?, '{"recipientName":"Test","city":"HCM"}'::jsonb, ?, 0, ?, 'VNPAY', 'UNPAID', 'PENDING', ?)
                RETURNING id
                """,
                Long.class,
                userId,
                finalPrice,
                finalPrice,
                Timestamp.from(createdAt)
        );
    }

    @Test
    @DisplayName("Happy & Security: Tạo link VNPay, kiểm tra IDOR, callback chữ ký + số tiền + chống xử lý trùng")
    void given_vnPayOrder_whenCreateAndCallback_thenUpdatesOrderAndIsIdempotent() throws Exception {
        Long orderId = insertTestOrder(customer.getId(), new BigDecimal("5000000"), Instant.now());

        // IDOR: otherCustomer cannot create payment for customer's order
        mockMvc.perform(post("/api/v1/payments/vnpay/create")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + orderId + "}"))
                .andExpect(status().isForbidden());

        // Owner creates VNPay payment
        MvcResult createRes = mockMvc.perform(post("/api/v1/payments/vnpay/create")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + orderId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.transactionRef").isNotEmpty())
                .andExpect(jsonPath("$.paymentUrl", containsString("vnp_SecureHash=")))
                .andReturn();

        String json = createRes.getResponse().getContentAsString();
        int idx = json.indexOf("\"transactionRef\":\"") + "\"transactionRef\":\"".length();
        String txnRef = json.substring(idx, json.indexOf("\"", idx));

        // 1. Tampered signature -> 400
        mockMvc.perform(get("/api/v1/payments/vnpay-callback")
                        .param("vnp_TxnRef", txnRef)
                        .param("vnp_Amount", "500000000")
                        .param("vnp_ResponseCode", "00")
                        .param("vnp_SecureHash", "invalid_hash"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("BUSINESS_RULE_VIOLATION"));

        // 2. Tampered amount (even with valid hash) -> 400
        Map<String, String> wrongAmountParams = new TreeMap<>();
        wrongAmountParams.put("vnp_TxnRef", txnRef);
        wrongAmountParams.put("vnp_Amount", "100000");
        wrongAmountParams.put("vnp_ResponseCode", "00");
        String wrongAmountHash = VnPaySignatureUtil.hmacSha512(HASH_SECRET, VnPaySignatureUtil.buildHashData(wrongAmountParams));

        mockMvc.perform(get("/api/v1/payments/vnpay-callback")
                        .param("vnp_TxnRef", txnRef)
                        .param("vnp_Amount", "100000")
                        .param("vnp_ResponseCode", "00")
                        .param("vnp_SecureHash", wrongAmountHash))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("BUSINESS_RULE_VIOLATION"));

        // 3. Valid callback -> PAID & SUCCESS
        Map<String, String> validParams = new TreeMap<>();
        validParams.put("vnp_TxnRef", txnRef);
        validParams.put("vnp_Amount", "500000000");
        validParams.put("vnp_ResponseCode", "00");
        validParams.put("vnp_TransactionStatus", "00");
        String validHash = VnPaySignatureUtil.hmacSha512(HASH_SECRET, VnPaySignatureUtil.buildHashData(validParams));

        mockMvc.perform(get("/api/v1/payments/vnpay-callback")
                        .param("vnp_TxnRef", txnRef)
                        .param("vnp_Amount", "500000000")
                        .param("vnp_ResponseCode", "00")
                        .param("vnp_TransactionStatus", "00")
                        .param("vnp_SecureHash", validHash))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.paymentStatus").value("PAID"));

        // 4. Duplicate callback (idempotency) -> still 200 without modifying state
        mockMvc.perform(get("/api/v1/payments/vnpay-callback")
                        .param("vnp_TxnRef", txnRef)
                        .param("vnp_Amount", "500000000")
                        .param("vnp_ResponseCode", "00")
                        .param("vnp_TransactionStatus", "00")
                        .param("vnp_SecureHash", validHash))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Giao dịch đã được xác nhận trước đó"));

        String orderPayStatus = jdbcTemplate.queryForObject(
                "SELECT payment_status FROM orders WHERE id = ?", String.class, orderId
        );
        assertEquals("PAID", orderPayStatus);
    }

    @Test
    @DisplayName("Scheduler: Đơn VNPAY quá 30 phút chưa trả tự động hủy, đánh dấu FAILED và hoàn lại tồn kho")
    void given_expiredUnpaidVnPayOrder_whenSweepRuns_thenCancelsAndRestoresStock() {
        Long productId = 1L;
        int stockBefore = jdbcTemplate.queryForObject(
                "SELECT stock_quantity FROM products WHERE id = ?", Integer.class, productId
        );
        jdbcTemplate.update("UPDATE products SET stock_quantity = ? WHERE id = ?", stockBefore - 2, productId);

        Instant expiredAt = Instant.now().minus(35, ChronoUnit.MINUTES);
        Long expiredOrderId = insertTestOrder(customer.getId(), new BigDecimal("3980000"), expiredAt);

        jdbcTemplate.update(
                """
                INSERT INTO order_items (order_id, product_id, product_name_snapshot, unit_price, quantity, subtotal)
                VALUES (?, ?, 'Intel Core i3-12100F', 1990000, 2, 3980000)
                """,
                expiredOrderId,
                productId
        );

        PaymentTransaction tx = paymentTransactionRepository.save(PaymentTransaction.builder()
                .orderId(expiredOrderId)
                .transactionRef("EXPIRED_" + expiredOrderId)
                .amount(new BigDecimal("3980000"))
                .status(PaymentTransactionStatus.PENDING)
                .build());

        int cancelled = paymentService.cancelExpiredVnPayOrders();
        assertEquals(1, cancelled);

        String orderStatus = jdbcTemplate.queryForObject("SELECT status FROM orders WHERE id = ?", String.class, expiredOrderId);
        assertEquals("CANCELLED", orderStatus);

        PaymentTransaction updatedTx = paymentTransactionRepository.findById(tx.getId()).orElseThrow();
        assertEquals(PaymentTransactionStatus.FAILED, updatedTx.getStatus());

        int stockAfter = jdbcTemplate.queryForObject(
                "SELECT stock_quantity FROM products WHERE id = ?", Integer.class, productId
        );
        assertEquals(stockBefore, stockAfter);
    }
}
