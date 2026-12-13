package com.smartbuildpc.backend.modules.catalog.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.catalog.dto.CategoryResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductDetailResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductReviewResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductSummaryResponse;
import com.smartbuildpc.backend.modules.catalog.entity.Product;
import com.smartbuildpc.backend.modules.catalog.entity.ProductStatus;
import com.smartbuildpc.backend.modules.catalog.entity.Review;
import com.smartbuildpc.backend.modules.catalog.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ProductRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ReviewRepository;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;

    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllByOrderByIdAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    public PageResponse<ProductSummaryResponse> searchProducts(
            String categoryCode,
            String q,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String color,
            int page,
            int size,
            String sortParam
    ) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Giá tối thiểu (minPrice) không được lớn hơn giá tối đa (maxPrice)"
            );
        }

        Pageable pageable = PageRequest.of(page, size, resolveSort(sortParam));
        Specification<Product> spec = buildProductSpecification(categoryCode, q, minPrice, maxPrice, color);

        Page<Product> productPage = productRepository.findAll(spec, pageable);
        List<Long> productIds = productPage.getContent().stream()
                .map(Product::getId)
                .toList();

        Map<Long, RatingStats> statsMap = fetchRatingStatsMap(productIds);

        Page<ProductSummaryResponse> mappedPage = productPage.map(product -> {
            RatingStats stats = statsMap.getOrDefault(product.getId(), RatingStats.EMPTY);
            return ProductSummaryResponse.from(product, stats.avgRating(), stats.reviewCount());
        });

        return PageResponse.from(mappedPage);
    }

    public ProductDetailResponse getProductDetail(Long id) {
        Product product = productRepository.findWithCategoryById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy sản phẩm với id: " + id
                ));

        RatingStats stats = fetchRatingStatsMap(List.of(id))
                .getOrDefault(id, RatingStats.EMPTY);

        return ProductDetailResponse.from(product, stats.avgRating(), stats.reviewCount());
    }

    public PageResponse<ProductReviewResponse> getProductReviews(Long productId, int page, int size) {
        if (!productRepository.existsById(productId)) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND,
                    "Không tìm thấy sản phẩm với id: " + productId
            );
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Review> reviewPage = reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(productId, pageable);
        return PageResponse.from(reviewPage.map(ProductReviewResponse::from));
    }

    private Specification<Product> buildProductSpecification(
            String categoryCode,
            String q,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String color
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Mặc định ẩn DISCONTINUED, vẫn giữ ACTIVE và OUT_OF_STOCK
            predicates.add(cb.notEqual(root.get("status"), ProductStatus.DISCONTINUED));

            if (categoryCode != null && !categoryCode.isBlank()) {
                predicates.add(cb.equal(
                        cb.upper(root.join("category").get("code")),
                        categoryCode.trim().toUpperCase(Locale.ROOT)
                ));
            }

            if (q != null && !q.isBlank()) {
                String pattern = "%" + escapeLikePattern(q.trim().toLowerCase(Locale.ROOT)) + "%";
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), pattern, '\\');
                Predicate brandMatch = cb.like(cb.lower(root.get("brand")), pattern, '\\');
                predicates.add(cb.or(nameMatch, brandMatch));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            if (color != null && !color.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("color")),
                        color.trim().toLowerCase(Locale.ROOT)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Map<Long, RatingStats> fetchRatingStatsMap(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return reviewRepository.findRatingStatsByProductIds(productIds).stream()
                .collect(Collectors.toMap(
                        ReviewRepository.ProductRatingProjection::getProductId,
                        proj -> new RatingStats(
                                roundOneDecimal(proj.getAvgRating()),
                                proj.getReviewCount() != null ? proj.getReviewCount() : 0L
                        )
                ));
    }

    private double roundOneDecimal(Double value) {
        if (value == null) {
            return 0.0;
        }
        return Math.round(value * 10.0) / 10.0;
    }

    private String escapeLikePattern(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private Sort resolveSort(String sortParam) {
        if (sortParam == null || sortParam.isBlank()) {
            return Sort.by(Sort.Order.asc("id"));
        }
        return switch (sortParam.trim().toLowerCase(Locale.ROOT)) {
            case "price_asc", "price,asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.asc("id"));
            case "price_desc", "price,desc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.asc("id"));
            case "newest", "created_at,desc" -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            default -> Sort.by(Sort.Order.asc("id"));
        };
    }

    private record RatingStats(double avgRating, long reviewCount) {
        private static final RatingStats EMPTY = new RatingStats(0.0, 0L);
    }
}
