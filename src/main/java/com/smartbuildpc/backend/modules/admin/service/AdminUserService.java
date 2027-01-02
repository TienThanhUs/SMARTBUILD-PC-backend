package com.smartbuildpc.backend.modules.admin.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.admin.dto.AdminCreateUserRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminUserResponse;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.service.CartInitializer;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "fullName", "email", "role", "isActive", "createdAt"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CartInitializer cartInitializer;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> getUsers(
            Role role,
            Boolean active,
            String keyword,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String resolvedSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = "id".equals(resolvedSort)
                ? Sort.by(direction, "id")
                : Sort.by(new Sort.Order(direction, resolvedSort), new Sort.Order(Sort.Direction.DESC, "id"));
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("isActive"), active));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("phone"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<User> userPage = userRepository.findAll(spec, pageable);
        return PageResponse.from(userPage.map(AdminUserResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long id) {
        return AdminUserResponse.from(findOrThrow(id));
    }

    @Transactional
    public AdminUserResponse createUser(AdminCreateUserRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Email đã được sử dụng: " + normalizedEmail
            );
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(normalizePhone(request.getPhone()))
                .role(request.getRole())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        User saved = userRepository.save(user);
        if (saved.getRole() == Role.CUSTOMER) {
            cartInitializer.initializeCartForUser(saved);
        }

        return AdminUserResponse.from(saved);
    }

    @Transactional
    public AdminUserResponse updateUserRole(Long id, Role newRole, Long currentAdminId) {
        User user = findOrThrow(id);
        if (id.equals(currentAdminId) && newRole != Role.ADMIN) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Không thể tự hạ quyền tài khoản Admin đang đăng nhập"
            );
        }

        user.setRole(newRole);
        User saved = userRepository.save(user);
        if (newRole == Role.CUSTOMER) {
            cartInitializer.initializeCartForUser(saved);
        }
        return AdminUserResponse.from(saved);
    }

    @Transactional
    public AdminUserResponse updateUserStatus(Long id, boolean isActive, Long currentAdminId) {
        User user = findOrThrow(id);
        if (id.equals(currentAdminId) && !isActive) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Không thể tự khóa tài khoản Admin đang đăng nhập"
            );
        }

        user.setIsActive(isActive);
        return AdminUserResponse.from(userRepository.save(user));
    }

    private User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy tài khoản với id: " + id
                ));
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }
        String trimmed = phone.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
