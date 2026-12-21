package com.smartbuildpc.backend.modules.product.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.product.dto.ProductDetailResponse;
import com.smartbuildpc.backend.modules.product.dto.ProductInfoDto;
import com.smartbuildpc.backend.modules.product.dto.ProductListResponse;
import com.smartbuildpc.backend.modules.product.dto.ProductSummaryDto;
import com.smartbuildpc.backend.modules.product.dto.ReviewSummaryDto;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.product.specification.ProductSpecification;
import com.smartbuildpc.backend.modules.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "price", "name", "createdAt");

    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public ProductListResponse getProducts(
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String socket,
            String keyword,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        return getProducts(category, minPrice, maxPrice, socket, null, null, keyword, page, size, sortBy, sortDir);
    }

    @Transactional(readOnly = true)
    public ProductListResponse getProducts(
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String socket,
            String ramType,
            String formFactor,
            String keyword,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        validateListParams(minPrice, maxPrice, page, size, sortBy, sortDir);

        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<Product> productPage = productRepository.findAll(
                ProductSpecification.filterBy(category, minPrice, maxPrice, socket, ramType, formFactor, keyword),
                pageable
        );

        List<ProductSummaryDto> items = productPage.getContent().stream()
                .map(ProductSummaryDto::from)
                .toList();

        return ProductListResponse.builder()
                .totalItems(productPage.getTotalElements())
                .totalPages(productPage.getTotalPages())
                .products(items)
                .build();
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProductDetail(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "ID sản phẩm phải lớn hơn 0");
        }

        Product product = productRepository.findWithCategoryById(id)
                .filter(p -> p.getStatus() != ProductStatus.INACTIVE)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm với ID: " + id));

        List<ReviewSummaryDto> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(id).stream()
                .map(ReviewSummaryDto::from)
                .toList();

        return ProductDetailResponse.builder()
                .productInfo(ProductInfoDto.from(product))
                .specs(product.getSpecs())
                .reviews(reviews)
                .build();
    }

    private void validateListParams(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "minPrice phải lớn hơn hoặc bằng 0");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "maxPrice phải lớn hơn hoặc bằng 0");
        }
        if (minPrice != null && maxPrice != null && maxPrice.compareTo(minPrice) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "maxPrice phải lớn hơn hoặc bằng minPrice");
        }
        if (page < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "page phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "size phải nằm trong khoảng từ 1 đến 50");
        }
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "sortBy không hợp lệ");
        }
        if (!"asc".equalsIgnoreCase(sortDir) && !"desc".equalsIgnoreCase(sortDir)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "sortDir chỉ chấp nhận 'asc' hoặc 'desc'");
        }
    }
}
