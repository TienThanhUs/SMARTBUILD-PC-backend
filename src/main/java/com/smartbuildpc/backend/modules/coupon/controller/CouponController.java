package com.smartbuildpc.backend.modules.coupon.controller;

import com.smartbuildpc.backend.modules.coupon.dto.CouponValidateRequest;
import com.smartbuildpc.backend.modules.coupon.dto.CouponValidateResponse;
import com.smartbuildpc.backend.modules.coupon.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
@Tag(name = "Coupon", description = "API kiểm tra và tính toán mã giảm giá")
public class CouponController {

    private final CouponService couponService;

    @PostMapping("/validate")
    @Operation(summary = "Kiểm tra tính hợp lệ của mã giảm giá và tính số tiền được giảm")
    public ResponseEntity<CouponValidateResponse> validateCoupon(
            @Valid @RequestBody CouponValidateRequest request
    ) {
        return ResponseEntity.ok(couponService.validateCoupon(request));
    }
}
