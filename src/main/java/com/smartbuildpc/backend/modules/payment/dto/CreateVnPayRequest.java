package com.smartbuildpc.backend.modules.payment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateVnPayRequest {

    @NotNull(message = "orderId không được để trống")
    @Positive(message = "orderId phải > 0")
    private Long orderId;
}
