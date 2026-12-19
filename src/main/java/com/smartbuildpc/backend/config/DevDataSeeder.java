package com.smartbuildpc.backend.config;

import com.smartbuildpc.backend.modules.auth.entity.Address;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.service.CartInitializer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CartInitializer cartInitializer;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedUsers();
        seedCoupons();
    }

    private void seedUsers() {
        createUserIfMissing(
                "Quản trị viên SmartBuild",
                "admin@smartbuildpc.vn",
                "Admin@123",
                "0901000001",
                Role.ADMIN,
                false
        );
        createUserIfMissing(
                "Nhân viên Kho SmartBuild",
                "staff@smartbuildpc.vn",
                "Staff@123",
                "0901000002",
                Role.STAFF,
                false
        );
        createUserIfMissing(
                "Khách hàng Mẫu",
                "customer@smartbuildpc.vn",
                "Customer@123",
                "0901000003",
                Role.CUSTOMER,
                true
        );
    }

    private void createUserIfMissing(
            String fullName,
            String email,
            String rawPassword,
            String phone,
            Role role,
            boolean withDefaultAddress
    ) {
        if (userRepository.existsByEmail(email)) {
            return;
        }

        User user = User.builder()
                .fullName(fullName)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .phone(phone)
                .role(role)
                .isActive(true)
                .build();

        User saved = userRepository.save(user);

        if (role == Role.CUSTOMER) {
            cartInitializer.initializeCartForUser(saved);
            if (withDefaultAddress) {
                addressRepository.save(Address.builder()
                        .user(saved)
                        .recipientName(fullName)
                        .phone(phone)
                        .street("227 Nguyễn Văn Cừ")
                        .ward("Phường 4")
                        .district("Quận 5")
                        .city("TP. Hồ Chí Minh")
                        .isDefault(true)
                        .build());
            }
        }
        log.info("Seeded dev user: {} ({})", email, role);
    }

    private void seedCoupons() {
        Instant now = Instant.now();
        Timestamp validFrom = Timestamp.from(now.minus(1, ChronoUnit.DAYS));
        Timestamp validUntil = Timestamp.from(now.plus(365, ChronoUnit.DAYS));

        jdbcTemplate.update(
                """
                INSERT INTO coupons (code, discount_type, discount_value, min_order_value, max_discount_amount, usage_limit, used_count, valid_from, valid_until, is_active)
                VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?, TRUE)
                ON CONFLICT (code) DO NOTHING
                """,
                "SMARTBUILD10",
                "PERCENTAGE",
                new BigDecimal("10.00"),
                new BigDecimal("5000000.00"),
                new BigDecimal("1000000.00"),
                100,
                validFrom,
                validUntil
        );

        jdbcTemplate.update(
                """
                INSERT INTO coupons (code, discount_type, discount_value, min_order_value, max_discount_amount, usage_limit, used_count, valid_from, valid_until, is_active)
                VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?, TRUE)
                ON CONFLICT (code) DO NOTHING
                """,
                "NEWPC500K",
                "FIXED_AMOUNT",
                new BigDecimal("500000.00"),
                new BigDecimal("10000000.00"),
                null,
                50,
                validFrom,
                validUntil
        );
    }
}
