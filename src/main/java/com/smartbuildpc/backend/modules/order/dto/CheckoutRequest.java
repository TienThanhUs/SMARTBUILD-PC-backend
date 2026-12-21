package com.smartbuildpc.backend.modules.order.dto;

import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutRequest {

    @NotNull(message = "addressId không được để trống")
    @Positive(message = "addressId phải > 0")
    private Long addressId;

    private String couponCode;

    private PaymentMethod paymentMethod;

    private List<Long> cartItemIds;

    private String note;
}
