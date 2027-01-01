package com.smartbuildpc.backend.modules.admin.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.admin.dto.AdminCouponRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminCouponResponse;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import com.smartbuildpc.backend.modules.coupon.repository.CouponRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminCouponService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "code", "discountValue", "usageLimit", "usedCount", "validFrom", "validUntil", "isActive"
    );

    private final CouponRepository couponRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminCouponResponse> getCoupons(
            Boolean active,
            String keyword,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String resolvedSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "id";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = "id".equals(resolvedSort)
                ? Sort.by(direction, "id")
                : Sort.by(new Sort.Order(direction, resolvedSort), new Sort.Order(Sort.Direction.DESC, "id"));
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Specification<Coupon> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (active != null) {
                predicates.add(cb.equal(root.get("isActive"), active));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("code")), pattern));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Coupon> couponPage = couponRepository.findAll(spec, pageable);
        return PageResponse.from(couponPage.map(AdminCouponResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminCouponResponse getCouponById(Long id) {
        return AdminCouponResponse.from(findOrThrow(id));
    }

    @Transactional
    public AdminCouponResponse createCoupon(AdminCouponRequest request) {
        String code = normalizeCode(request.getCode());
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Mã giảm giá đã tồn tại: " + code
            );
        }

        validateBusinessRules(request);

        Coupon coupon = Coupon.builder()
                .code(code)
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue().setScale(2, RoundingMode.HALF_UP))
                .minOrderValue(request.getMinOrderValue() != null
                        ? request.getMinOrderValue().setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .maxDiscountAmount(request.getMaxDiscountAmount() != null
                        ? request.getMaxDiscountAmount().setScale(2, RoundingMode.HALF_UP)
                        : null)
                .usageLimit(request.getUsageLimit())
                .usedCount(0)
                .validFrom(request.getValidFrom())
                .validUntil(request.getValidUntil())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        return AdminCouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public AdminCouponResponse updateCoupon(Long id, AdminCouponRequest request) {
        Coupon coupon = findOrThrow(id);
        String code = normalizeCode(request.getCode());

        if (couponRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Mã giảm giá đã tồn tại: " + code
            );
        }

        validateBusinessRules(request);

        if (request.getUsageLimit() < coupon.getUsedCount()) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Giới hạn sử dụng không được nhỏ hơn số lượt đã dùng (" + coupon.getUsedCount() + ")"
            );
        }

        coupon.setCode(code);
        coupon.setDiscountType(request.getDiscountType());
        coupon.setDiscountValue(request.getDiscountValue().setScale(2, RoundingMode.HALF_UP));
        coupon.setMinOrderValue(request.getMinOrderValue() != null
                ? request.getMinOrderValue().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        coupon.setMaxDiscountAmount(request.getMaxDiscountAmount() != null
                ? request.getMaxDiscountAmount().setScale(2, RoundingMode.HALF_UP)
                : null);
        coupon.setUsageLimit(request.getUsageLimit());
        coupon.setValidFrom(request.getValidFrom());
        coupon.setValidUntil(request.getValidUntil());
        if (request.getIsActive() != null) {
            coupon.setIsActive(request.getIsActive());
        }

        return AdminCouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public AdminCouponResponse updateCouponStatus(Long id, boolean isActive) {
        Coupon coupon = findOrThrow(id);
        coupon.setIsActive(isActive);
        return AdminCouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = findOrThrow(id);
        if (coupon.getUsedCount() != null && coupon.getUsedCount() > 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Không thể xóa mã giảm giá đã được sử dụng; hãy tạm ngưng hoạt động thay thế"
            );
        }
        couponRepository.delete(coupon);
    }

    private void validateBusinessRules(AdminCouponRequest request) {
        if (!request.getValidUntil().isAfter(request.getValidFrom())) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Thời gian kết thúc (validUntil) phải sau thời gian bắt đầu (validFrom)"
            );
        }
        if (request.getDiscountType() == DiscountType.PERCENTAGE
                && request.getDiscountValue().compareTo(ONE_HUNDRED) > 0) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Giá trị giảm theo phần trăm không được vượt quá 100%"
            );
        }
    }

    private Coupon findOrThrow(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy mã giảm giá với id: " + id
                ));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
