package com.smartbuildpc.backend.modules.admin.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductDeleteResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductResponse;
import com.smartbuildpc.backend.modules.cart.repository.CartItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.review.repository.ReviewRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminProductService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "price", "stockQuantity", "status", "createdAt", "updatedAt"
    );

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartItemRepository cartItemRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminProductResponse> getProducts(
            Long categoryId,
            ProductStatus status,
            String keyword,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String resolvedSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "id";
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, resolvedSortBy));

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("brand"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Product> productPage = productRepository.findAll(spec, pageable);
        return PageResponse.from(productPage.map(AdminProductResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminProductResponse getProductById(Long id) {
        return AdminProductResponse.from(findProductOrThrow(id));
    }

    @Transactional
    public AdminProductResponse createProduct(AdminProductRequest request) {
        Category category = findCategoryOrThrow(request.getCategoryId());
        ProductStatus resolvedStatus = resolveStatus(request.getStatus(), request.getStockQuantity());

        Product product = Product.builder()
                .category(category)
                .name(request.getName().trim())
                .brand(normalizeOptional(request.getBrand()))
                .price(request.getPrice().setScale(2, RoundingMode.HALF_UP))
                .stockQuantity(request.getStockQuantity())
                .status(resolvedStatus)
                .imageUrl(normalizeOptional(request.getImageUrl()))
                .description(normalizeOptional(request.getDescription()))
                .color(normalizeOptional(request.getColor()))
                .specs(request.getSpecs() != null ? new HashMap<>(request.getSpecs()) : new HashMap<>())
                .build();

        return AdminProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public AdminProductResponse updateProduct(Long id, AdminProductRequest request) {
        Product product = findProductOrThrow(id);
        Category category = findCategoryOrThrow(request.getCategoryId());

        ProductStatus nextStatus = resolveStatus(
                request.getStatus() != null ? request.getStatus() : product.getStatus(),
                request.getStockQuantity()
        );

        product.setCategory(category);
        product.setName(request.getName().trim());
        product.setBrand(normalizeOptional(request.getBrand()));
        product.setPrice(request.getPrice().setScale(2, RoundingMode.HALF_UP));
        product.setStockQuantity(request.getStockQuantity());
        product.setStatus(nextStatus);
        product.setImageUrl(normalizeOptional(request.getImageUrl()));
        product.setDescription(normalizeOptional(request.getDescription()));
        product.setColor(normalizeOptional(request.getColor()));
        if (request.getSpecs() != null) {
            product.setSpecs(new HashMap<>(request.getSpecs()));
        }

        return AdminProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public AdminProductDeleteResponse deleteProduct(Long id) {
        Product product = findProductOrThrow(id);
        boolean referenced = orderItemRepository.existsByProductId(id)
                || cartItemRepository.existsByProductId(id)
                || reviewRepository.existsByProductId(id);

        if (referenced) {
            product.setStatus(ProductStatus.DISCONTINUED);
            Product saved = productRepository.save(product);
            return AdminProductDeleteResponse.builder()
                    .id(saved.getId())
                    .softDeleted(true)
                    .status(saved.getStatus())
                    .message("Sản phẩm đã phát sinh dữ liệu liên quan nên được chuyển sang ngừng kinh doanh (DISCONTINUED)")
                    .build();
        }

        productRepository.delete(product);
        return AdminProductDeleteResponse.builder()
                .id(id)
                .softDeleted(false)
                .status(null)
                .message("Đã xóa sản phẩm vĩnh viễn")
                .build();
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findWithCategoryById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy sản phẩm với id: " + id
                ));
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy danh mục với id: " + categoryId
                ));
    }

    private ProductStatus resolveStatus(ProductStatus requestedStatus, int stockQuantity) {
        if (requestedStatus == null) {
            return stockQuantity > 0 ? ProductStatus.ACTIVE : ProductStatus.OUT_OF_STOCK;
        }
        if (requestedStatus == ProductStatus.ACTIVE && stockQuantity == 0) {
            return ProductStatus.OUT_OF_STOCK;
        }
        if (requestedStatus == ProductStatus.OUT_OF_STOCK && stockQuantity > 0) {
            return ProductStatus.ACTIVE;
        }
        return requestedStatus;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
