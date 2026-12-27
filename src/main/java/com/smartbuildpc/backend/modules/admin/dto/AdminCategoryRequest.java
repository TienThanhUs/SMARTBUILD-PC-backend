package com.smartbuildpc.backend.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCategoryRequest {

    @NotBlank(message = "Mã danh mục là bắt buộc")
    @Size(max = 50, message = "Mã danh mục tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã danh mục chỉ gồm chữ cái, số, dấu gạch dưới hoặc gạch ngang")
    private String code;

    @NotBlank(message = "Tên danh mục là bắt buộc")
    @Size(max = 100, message = "Tên danh mục tối đa 100 ký tự")
    private String name;

    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
    private String description;
}
