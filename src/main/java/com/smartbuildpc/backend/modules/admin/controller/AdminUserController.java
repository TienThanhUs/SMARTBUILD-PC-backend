package com.smartbuildpc.backend.modules.admin.controller;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminCreateUserRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminUserResponse;
import com.smartbuildpc.backend.modules.admin.dto.UpdateStatusRequest;
import com.smartbuildpc.backend.modules.admin.dto.UpdateUserRoleRequest;
import com.smartbuildpc.backend.modules.admin.service.AdminUserService;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin - Users", description = "API quản lý tài khoản người dùng dành cho Admin")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "Lấy danh sách tài khoản (lọc theo role, trạng thái, từ khóa và sắp xếp)")
    public ResponseEntity<PageResponse<AdminUserResponse>> getUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(adminUserService.getUsers(role, active, keyword, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết tài khoản")
    public ResponseEntity<AdminUserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(adminUserService.getUserById(id));
    }

    @PostMapping
    @Operation(summary = "Tạo tài khoản mới (CUSTOMER / STAFF / ADMIN)")
    public ResponseEntity<AdminUserResponse> createUser(
            @Valid @RequestBody AdminCreateUserRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminUserService.createUser(request));
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Phân quyền lại vai trò tài khoản")
    public ResponseEntity<AdminUserResponse> updateUserRole(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return ResponseEntity.ok(adminUserService.updateUserRole(id, request.getRole(), principal.getId()));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Khóa hoặc mở khóa tài khoản")
    public ResponseEntity<AdminUserResponse> updateUserStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return ResponseEntity.ok(adminUserService.updateUserStatus(id, request.getIsActive(), principal.getId()));
    }
}
