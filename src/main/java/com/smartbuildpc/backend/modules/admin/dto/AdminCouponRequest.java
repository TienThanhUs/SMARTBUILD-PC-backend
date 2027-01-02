package com.smartbuildpc.backend.modules.admin.dto;

import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponRequest {

    @NotBlank(message = "Mã giảm giá là bắt buộc")
    @Size(max = 50, message = "Mã giảm giá tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã giảm giá chỉ gồm chữ cái, số, dấu gạch dưới hoặc gạch ngang")
    private String code;

    @NotNull(message = "Loại giảm giá là bắt buộc")
    private DiscountType discountType;

    @NotNull(message = "Giá trị giảm giá là bắt buộc")
    @DecimalMin(value = "0.01", message = "Giá trị giảm giá phải > 0")
    @Digits(integer = 13, fraction = 2, message = "Giá trị giảm tối đa 13 chữ số nguyên và 2 chữ số thập phân")
    private BigDecimal discountValue;

    @DecimalMin(value = "0.0", inclusive = true, message = "Giá trị đơn hàng tối thiểu phải >= 0")
    @Digits(integer = 13, fraction = 2, message = "Giá trị đơn hàng tối thiểu tối đa 13 chữ số nguyên và 2 chữ số thập phân")
    private BigDecimal minOrderValue;

    @DecimalMin(value = "0.0", inclusive = true, message = "Mức giảm tối đa phải >= 0")
    @Digits(integer = 13, fraction = 2, message = "Mức giảm tối đa không vượt quá 13 chữ số nguyên và 2 chữ số thập phân")
    private BigDecimal maxDiscountAmount;

    @NotNull(message = "Giới hạn lượt sử dụng là bắt buộc")
    @Min(value = 1, message = "Giới hạn lượt sử dụng phải >= 1")
    private Integer usageLimit;

    @NotNull(message = "Thời gian bắt đầu hiệu lực là bắt buộc")
    private Instant validFrom;

    @NotNull(message = "Thời gian kết thúc hiệu lực là bắt buộc")
    private Instant validUntil;

    private Boolean isActive;
}
