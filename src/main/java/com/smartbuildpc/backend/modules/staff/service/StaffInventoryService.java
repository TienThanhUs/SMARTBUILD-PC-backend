package com.smartbuildpc.backend.modules.staff.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.staff.dto.AdjustStockRequest;
import com.smartbuildpc.backend.modules.staff.dto.AdjustStockResponse;
import com.smartbuildpc.backend.modules.staff.dto.StaffInventoryItemResponse;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class StaffInventoryService {

    private static final int MAX_PAGE_SIZE = 100;
    public static final int DEFAULT_LOW_STOCK_THRESHOLD = 5;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "price", "stockQuantity", "status", "updatedAt"
    );

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponse<StaffInventoryItemResponse> getInventory(
            Long categoryId,
            String keyword,
            Boolean lowStock,
            Integer threshold,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int effectiveThreshold = (threshold != null && threshold >= 0) ? threshold : DEFAULT_LOW_STOCK_THRESHOLD;

        String defaultSort = Boolean.TRUE.equals(lowStock) ? "stockQuantity" : "id";
        String resolvedSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : defaultSort;
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = "id".equals(resolvedSort)
                ? Sort.by(direction, "id")
                : Sort.by(new Sort.Order(direction, resolvedSort), new Sort.Order(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("brand"), "")), pattern)
                ));
            }
            if (Boolean.TRUE.equals(lowStock)) {
                predicates.add(cb.lessThanOrEqualTo(root.get("stockQuantity"), effectiveThreshold));
                predicates.add(cb.notEqual(root.get("status"), ProductStatus.DISCONTINUED));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Product> productPage = productRepository.findAll(spec, pageable);
        return PageResponse.from(productPage.map(StaffInventoryItemResponse::from));
    }

    @Transactional
    public AdjustStockResponse adjustStock(Long productId, AdjustStockRequest request, Long actorId) {
        int change = request.getChange();
        if (change == 0) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Số lượng điều chỉnh tồn kho phải khác 0"
            );
        }

        Product product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy sản phẩm với id: " + productId
                ));

        int previousStock = product.getStockQuantity();
        long computed = (long) previousStock + change;
        if (computed < 0) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Tồn kho không đủ để giảm (hiện có: " + previousStock + ", điều chỉnh: " + change + ")"
            );
        }
        if (computed > Integer.MAX_VALUE) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Số lượng tồn kho vượt quá giới hạn cho phép"
            );
        }

        int newStock = (int) computed;
        product.setStockQuantity(newStock);

        if (newStock == 0 && product.getStatus() == ProductStatus.ACTIVE) {
            product.setStatus(ProductStatus.OUT_OF_STOCK);
        } else if (newStock > 0 && product.getStatus() == ProductStatus.OUT_OF_STOCK) {
            product.setStatus(ProductStatus.ACTIVE);
        }

        Product saved = productRepository.save(product);
        String trimmedReason = request.getReason().trim();
        log.info("Inventory adjusted: productId={}, actorId={}, previousStock={}, change={}, newStock={}, reason={}",
                productId, actorId, previousStock, change, newStock, trimmedReason);

        return AdjustStockResponse.builder()
                .productId(saved.getId())
                .name(saved.getName())
                .previousStock(previousStock)
                .stock(saved.getStockQuantity())
                .stockQuantity(saved.getStockQuantity())
                .change(change)
                .reason(trimmedReason)
                .status(saved.getStatus())
                .updatedAt(saved.getUpdatedAt())
                .build();
    }
}
