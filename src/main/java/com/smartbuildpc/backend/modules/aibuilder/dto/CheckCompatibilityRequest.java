package com.smartbuildpc.backend.modules.aibuilder.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CheckCompatibilityRequest {

    @NotEmpty(message = "Danh sách linh kiện không được để trống")
    @Size(min = 2, max = 15, message = "Cần chọn từ 2 đến 15 linh kiện để kiểm tra")
    private List<@NotNull(message = "ID linh kiện không được null") @Positive(message = "ID linh kiện phải > 0") Long> componentIds;
}
