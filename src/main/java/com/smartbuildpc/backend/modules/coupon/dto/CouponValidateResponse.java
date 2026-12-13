package com.smartbuildpc.backend.modules.coupon.dto;

import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponValidateResponse {

    private boolean valid;
    private Long couponId;
    private String code;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal maxDiscountAmount;
    private BigDecimal minOrderValue;
    private BigDecimal orderTotal;
    private BigDecimal discountAmount;
    private BigDecimal finalPrice;

    public static CouponValidateResponse from(CouponValidationResult result, BigDecimal orderTotal) {
        var coupon = result.coupon();
        return CouponValidateResponse.builder()
                .valid(true)
                .couponId(coupon.getId())
                .code(coupon.getCode())
                .discountType(coupon.getDiscountType())
                .discountValue(coupon.getDiscountValue())
                .maxDiscountAmount(coupon.getMaxDiscountAmount())
                .minOrderValue(coupon.getMinOrderValue())
                .orderTotal(orderTotal)
                .discountAmount(result.discountAmount())
                .finalPrice(result.finalPrice())
                .build();
    }
}
