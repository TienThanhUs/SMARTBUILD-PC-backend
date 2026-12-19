package com.smartbuildpc.backend.modules.catalog.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.catalog.dto.CategoryResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductDetailResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductReviewResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductSummaryResponse;
import com.smartbuildpc.backend.modules.catalog.entity.Category;
import com.smartbuildpc.backend.modules.catalog.entity.Product;
import com.smartbuildpc.backend.modules.catalog.entity.ProductStatus;
import com.smartbuildpc.backend.modules.catalog.entity.Review;
import com.smartbuildpc.backend.modules.catalog.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ProductRepository;
import com.smartbuildpc.backend.modules.catalog.repository.ReviewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @InjectMocks
    private CatalogService catalogService;

    @Test
    @DisplayName("Trả về danh sách danh mục theo thứ tự")
    void getAllCategories_returnsOrderedCategories() {
        Category cpu = Category.builder().id(1L).code("CPU").name("Vi xử lý").description("CPU").build();
        Category gpu = Category.builder().id(2L).code("GPU").name("Card đồ họa").description("GPU").build();
        given(categoryRepository.findAllByOrderByIdAsc()).willReturn(List.of(cpu, gpu));

        List<CategoryResponse> result = catalogService.getAllCategories();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getCode()).isEqualTo("CPU");
        assertThat(result.get(1).getCode()).isEqualTo("GPU");
    }

    @Test
    @DisplayName("Tìm kiếm sản phẩm gắn kèm avgRating và reviewCount chính xác")
    void searchProducts_attachesAverageRatingAndReviewCount() {
        Category cpu = Category.builder().id(1L).code("CPU").name("Vi xử lý").build();
        Product p1 = Product.builder()
                .id(10L)
                .category(cpu)
                .name("Intel Core i5-14600K")
                .brand("Intel")
                .price(new BigDecimal("7990000.00"))
                .stockQuantity(0)
                .status(ProductStatus.OUT_OF_STOCK)
                .color("Silver")
                .specs(Map.of("socket", "LGA1700", "tdp", 125))
                .build();

        given(productRepository.findAll(any(Specification.class), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(p1)));

        ReviewRepository.ProductRatingProjection stats = new ReviewRepository.ProductRatingProjection() {
            @Override
            public Long getProductId() {
                return 10L;
            }

            @Override
            public Double getAvgRating() {
                return 4.6667;
            }

            @Override
            public Long getReviewCount() {
                return 3L;
            }
        };
        given(reviewRepository.findRatingStatsByProductIds(anyList())).willReturn(List.of(stats));

        PageResponse<ProductSummaryResponse> page = catalogService.searchProducts(
                "CPU", "Intel", null, null, null, 0, 12, null
        );

        assertThat(page.getContent()).hasSize(1);
        ProductSummaryResponse item = page.getContent().getFirst();
        assertThat(item.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        assertThat(item.getAvgRating()).isEqualTo(4.7);
        assertThat(item.getReviewCount()).isEqualTo(3L);
        assertThat(item.getSpecs()).containsEntry("socket", "LGA1700");
    }

    @Test
    @DisplayName("minPrice > maxPrice ném BusinessException 400 BUSINESS_RULE_VIOLATION")
    void searchProducts_minGreaterThanMax_throwsBusinessException() {
        assertThatThrownBy(() -> catalogService.searchProducts(
                null, null, new BigDecimal("5000000"), new BigDecimal("1000000"), null, 0, 12, null
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION));
    }

    @Test
    @DisplayName("getProductDetail trả chi tiết gồm specs JSONB, stockQuantity, status, avgRating, reviewCount")
    void getProductDetail_returnsFullDetails() {
        Category gpu = Category.builder().id(4L).code("GPU").name("Card đồ họa").build();
        Product product = Product.builder()
                .id(20L)
                .category(gpu)
                .name("RTX 4070 Super")
                .brand("NVIDIA")
                .price(new BigDecimal("16500000.00"))
                .stockQuantity(5)
                .status(ProductStatus.ACTIVE)
                .specs(Map.of("vram", "12GB", "tdp", 220))
                .build();

        given(productRepository.findWithCategoryById(20L)).willReturn(Optional.of(product));
        given(reviewRepository.findRatingStatsByProductIds(List.of(20L))).willReturn(List.of());

        ProductDetailResponse detail = catalogService.getProductDetail(20L);

        assertThat(detail.getId()).isEqualTo(20L);
        assertThat(detail.getCategoryCode()).isEqualTo("GPU");
        assertThat(detail.getStockQuantity()).isEqualTo(5);
        assertThat(detail.getStatus()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(detail.getSpecs()).containsEntry("vram", "12GB");
        assertThat(detail.getAvgRating()).isEqualTo(0.0);
        assertThat(detail.getReviewCount()).isEqualTo(0L);
    }

    @Test
    @DisplayName("getProductDetail không tồn tại trả 404 RESOURCE_NOT_FOUND")
    void getProductDetail_notFound_throwsResourceNotFound() {
        given(productRepository.findWithCategoryById(999L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.getProductDetail(999L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Test
    @DisplayName("getProductReviews trả danh sách đánh giá theo trang")
    void getProductReviews_returnsPagedReviews() {
        Product product = Product.builder().id(5L).name("RAM 32GB").build();
        User author = User.builder().id(1L).fullName("Trần Hồng Thiên").build();
        Review review = Review.builder()
                .id(100L)
                .product(product)
                .user(author)
                .rating(5)
                .comment("Chạy ổn định")
                .createdAt(Instant.now())
                .build();

        given(productRepository.existsById(5L)).willReturn(true);
        given(reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(any(Long.class), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(review)));

        PageResponse<ProductReviewResponse> reviews = catalogService.getProductReviews(5L, 0, 10);

        assertThat(reviews.getContent()).hasSize(1);
        assertThat(reviews.getContent().getFirst().getUserName()).isEqualTo("Trần Hồng Thiên");
        assertThat(reviews.getContent().getFirst().getRating()).isEqualTo(5);
    }
}
