package com.smartbuildpc.backend.modules.catalog.controller;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductDetailResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductReviewResponse;
import com.smartbuildpc.backend.modules.catalog.dto.ProductSummaryResponse;
import com.smartbuildpc.backend.modules.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@Validated
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Catalog - Products", description = "API sản phẩm linh kiện và đánh giá")
public class ProductController {

    private final CatalogService catalogService;

    @GetMapping
    @Operation(summary = "Tìm kiếm, lọc và phân trang danh sách sản phẩm (ẩn DISCONTINUED)")
    public ResponseEntity<PageResponse<ProductSummaryResponse>> getProducts(
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DecimalMin(value = "0.0", message = "minPrice phải >= 0") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin(value = "0.0", message = "maxPrice phải >= 0") BigDecimal maxPrice,
            @RequestParam(required = false) String color,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page phải >= 0") int page,
            @RequestParam(defaultValue = "12") @Min(value = 1, message = "size phải >= 1") @Max(value = 100, message = "size tối đa 100") int size,
            @RequestParam(required = false) String sort
    ) {
        return ResponseEntity.ok(
                catalogService.searchProducts(categoryCode, q, minPrice, maxPrice, color, page, size, sort)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết sản phẩm gồm specs JSONB, tồn kho, trạng thái và điểm đánh giá")
    public ResponseEntity<ProductDetailResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(catalogService.getProductDetail(id));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "Lấy danh sách đánh giá của sản phẩm")
    public ResponseEntity<PageResponse<ProductReviewResponse>> getProductReviews(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page phải >= 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "size phải >= 1") @Max(value = 100, message = "size tối đa 100") int size
    ) {
        return ResponseEntity.ok(catalogService.getProductReviews(id, page, size));
    }
}
