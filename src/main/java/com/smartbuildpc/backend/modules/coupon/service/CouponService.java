package com.smartbuildpc.backend.modules.coupon.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.coupon.dto.CouponValidateRequest;
import com.smartbuildpc.backend.modules.coupon.dto.CouponValidateResponse;
import com.smartbuildpc.backend.modules.coupon.dto.CouponValidationResult;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import com.smartbuildpc.backend.modules.coupon.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CouponService {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private final CouponRepository couponRepository;
    private final Clock clock = Clock.systemUTC();

    @Transactional(readOnly = true)
    public CouponValidateResponse validateCoupon(CouponValidateRequest request) {
        CouponValidationResult result = validateAndCalculate(request.getCode(), request.getOrderTotal());
        return CouponValidateResponse.from(result, request.getOrderTotal().setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Validate coupon eligibility and compute discount/final amounts.
     * Designed to be reused directly by Order Checkout (POST /api/v1/orders).
     */
    @Transactional(readOnly = true)
    public CouponValidationResult validateAndCalculate(String rawCode, BigDecimal orderTotal) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Mã giảm giá không được để trống");
        }
        if (orderTotal == null || orderTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Tổng tiền đơn hàng phải >= 0");
        }

        String normalizedCode = rawCode.trim();
        Coupon coupon = couponRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Mã giảm giá không tồn tại: " + normalizedCode
                ));

        validateEligibility(coupon, orderTotal, Instant.now(clock));

        BigDecimal normalizedOrderTotal = orderTotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal discountAmount = calculateDiscountAmount(coupon, normalizedOrderTotal);
        BigDecimal finalPrice = normalizedOrderTotal.subtract(discountAmount);

        return new CouponValidationResult(coupon, discountAmount, finalPrice);
    }

    @Transactional
    public void incrementUsedCount(Long couponId) {
        int updated = couponRepository.incrementUsedCountIfAvailable(couponId);
        if (updated == 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Mã giảm giá đã hết lượt sử dụng"
            );
        }
    }

    @Transactional
    public void decrementUsedCount(Long couponId) {
        if (couponId != null) {
            couponRepository.decrementUsedCountIfPositive(couponId);
        }
    }

    private void validateEligibility(Coupon coupon, BigDecimal orderTotal, Instant now) {
        if (!Boolean.TRUE.equals(coupon.getIsActive())) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Mã giảm giá hiện không hoạt động"
            );
        }

        if (now.isBefore(coupon.getValidFrom())) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Mã giảm giá chưa đến thời gian áp dụng"
            );
        }

        if (now.isAfter(coupon.getValidUntil())) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Mã giảm giá đã hết hạn sử dụng"
            );
        }

        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Mã giảm giá đã hết lượt sử dụng"
            );
        }

        BigDecimal minOrderValue = coupon.getMinOrderValue() != null
                ? coupon.getMinOrderValue()
                : BigDecimal.ZERO;
        if (orderTotal.compareTo(minOrderValue) < 0) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Giá trị đơn hàng chưa đạt mức tối thiểu (" + minOrderValue + ") để áp dụng mã giảm giá"
            );
        }
    }

    private BigDecimal calculateDiscountAmount(Coupon coupon, BigDecimal orderTotal) {
        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = orderTotal
                    .multiply(coupon.getDiscountValue())
                    .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null
                    && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount().setScale(2, RoundingMode.HALF_UP);
            }
        } else {
            discount = coupon.getDiscountValue().setScale(2, RoundingMode.HALF_UP);
        }

        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (discount.compareTo(orderTotal) > 0) {
            discount = orderTotal;
        }
        return discount;
    }
}
