package com.smartbuildpc.backend.modules.aibuilder.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BuildPcRequest {

    @NotBlank(message = "Vui lòng nhập mô tả nhu cầu sử dụng")
    @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
    private String userPrompt;

    @NotNull(message = "Vui lòng nhập ngân sách tối đa")
    @Min(value = 5_000_000, message = "Ngân sách tối thiểu là 5.000.000 VNĐ")
    private BigDecimal maxBudget;

    @NotBlank(message = "Vui lòng chọn mục đích sử dụng")
    @Size(max = 100, message = "Mục đích sử dụng tối đa 100 ký tự")
    private String purpose;

    @Size(max = 30, message = "Tông màu tối đa 30 ký tự")
    private String preferredColor;
}
