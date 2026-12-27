package com.smartbuildpc.backend.modules.admin.dto;

import com.smartbuildpc.backend.modules.auth.entity.Role;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRoleRequest {

    @NotNull(message = "Vai trò (role) là bắt buộc")
    private Role role;
}
