package com.smartbuildpc.backend.modules.coupon.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.coupon.dto.CouponValidationResult;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import com.smartbuildpc.backend.modules.coupon.repository.CouponRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @InjectMocks
    private CouponService couponService;

    private Coupon activeCoupon(DiscountType type, String value, String minOrder, String maxDiscount) {
        Instant now = Instant.now();
        return Coupon.builder()
                .id(1L)
                .code("SMART10")
                .discountType(type)
                .discountValue(new BigDecimal(value))
                .minOrderValue(new BigDecimal(minOrder))
                .maxDiscountAmount(maxDiscount != null ? new BigDecimal(maxDiscount) : null)
                .usageLimit(100)
                .usedCount(10)
                .validFrom(now.minus(1, ChronoUnit.DAYS))
                .validUntil(now.plus(7, ChronoUnit.DAYS))
                .isActive(true)
                .build();
    }

    @Test
    @DisplayName("PERCENTAGE bị chặn bởi maxDiscountAmount")
    void validateAndCalculate_percentageCappedByMaxDiscount() {
        Coupon coupon = activeCoupon(DiscountType.PERCENTAGE, "10.00", "1000000.00", "500000.00");
        given(couponRepository.findByCodeIgnoreCase("SMART10")).willReturn(Optional.of(coupon));

        CouponValidationResult result = couponService.validateAndCalculate("SMART10", new BigDecimal("10000000"));

        assertThat(result.discountAmount()).isEqualByComparingTo("500000.00");
        assertThat(result.finalPrice()).isEqualByComparingTo("9500000.00");
    }

    @Test
    @DisplayName("PERCENTAGE không vượt maxDiscountAmount tính đúng phần trăm")
    void validateAndCalculate_percentageBelowCap() {
        Coupon coupon = activeCoupon(DiscountType.PERCENTAGE, "10.00", "1000000.00", "500000.00");
        given(couponRepository.findByCodeIgnoreCase("SMART10")).willReturn(Optional.of(coupon));

        CouponValidationResult result = couponService.validateAndCalculate("SMART10", new BigDecimal("2000000"));

        assertThat(result.discountAmount()).isEqualByComparingTo("200000.00");
        assertThat(result.finalPrice()).isEqualByComparingTo("1800000.00");
    }

    @Test
    @DisplayName("FIXED_AMOUNT bị chặn không vượt quá orderTotal")
    void validateAndCalculate_fixedAmountCappedAtOrderTotal() {
        Coupon coupon = activeCoupon(DiscountType.FIXED_AMOUNT, "500000.00", "0.00", null);
        given(couponRepository.findByCodeIgnoreCase("SMART10")).willReturn(Optional.of(coupon));

        CouponValidationResult result = couponService.validateAndCalculate("SMART10", new BigDecimal("300000"));

        assertThat(result.discountAmount()).isEqualByComparingTo("300000.00");
        assertThat(result.finalPrice()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Coupon hết hạn ném BusinessException 400 BUSINESS_RULE_VIOLATION")
    void validateAndCalculate_expiredCoupon_throwsBusinessRuleViolation() {
        Coupon coupon = activeCoupon(DiscountType.FIXED_AMOUNT, "100000.00", "0.00", null);
        coupon.setValidUntil(Instant.now().minus(1, ChronoUnit.HOURS));
        given(couponRepository.findByCodeIgnoreCase("SMART10")).willReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.validateAndCalculate("SMART10", new BigDecimal("1000000")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION));
    }

    @Test
    @DisplayName("Coupon đạt usageLimit ném BusinessException 400 BUSINESS_RULE_VIOLATION")
    void validateAndCalculate_usageLimitReached_throwsBusinessRuleViolation() {
        Coupon coupon = activeCoupon(DiscountType.FIXED_AMOUNT, "100000.00", "0.00", null);
        coupon.setUsedCount(100);
        given(couponRepository.findByCodeIgnoreCase("SMART10")).willReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.validateAndCalculate("SMART10", new BigDecimal("1000000")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION));
    }

    @Test
    @DisplayName("Đơn hàng chưa đạt minOrderValue ném BusinessException 400 BUSINESS_RULE_VIOLATION")
    void validateAndCalculate_belowMinOrder_throwsBusinessRuleViolation() {
        Coupon coupon = activeCoupon(DiscountType.FIXED_AMOUNT, "100000.00", "2000000.00", null);
        given(couponRepository.findByCodeIgnoreCase("SMART10")).willReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.validateAndCalculate("SMART10", new BigDecimal("1500000")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION));
    }
}
