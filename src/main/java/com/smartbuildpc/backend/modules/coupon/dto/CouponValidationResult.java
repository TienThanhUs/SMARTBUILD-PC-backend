package com.smartbuildpc.backend.modules.coupon.dto;

import com.smartbuildpc.backend.modules.coupon.entity.Coupon;

import java.math.BigDecimal;

/**
 * Shared coupon validation result for both /api/v1/coupons/validate and Order Checkout.
 */
public record CouponValidationResult(
        Coupon coupon,
        BigDecimal discountAmount,
        BigDecimal finalPrice
) {
}
