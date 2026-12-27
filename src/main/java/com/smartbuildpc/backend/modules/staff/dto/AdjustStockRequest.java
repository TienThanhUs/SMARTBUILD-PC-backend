package com.smartbuildpc.backend.modules.staff.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdjustStockRequest {

    @NotNull(message = "Số lượng điều chỉnh (change) là bắt buộc")
    private Integer change;

    @NotBlank(message = "Lý do điều chỉnh tồn kho là bắt buộc")
    @Size(max = 500, message = "Lý do điều chỉnh tối đa 500 ký tự")
    private String reason;
}
