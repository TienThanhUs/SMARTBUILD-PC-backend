package com.smartbuildpc.backend.modules.catalog.dto;

import com.smartbuildpc.backend.modules.catalog.entity.Product;
import com.smartbuildpc.backend.modules.catalog.entity.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailResponse {

    private Long id;
    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private String name;
    private String brand;
    private BigDecimal price;
    private Integer stockQuantity;
    private ProductStatus status;
    private String imageUrl;
    private String description;
    private String color;
    private Map<String, Object> specs;
    private Double avgRating;
    private Long reviewCount;
    private Instant createdAt;
    private Instant updatedAt;

    public static ProductDetailResponse from(Product product, Double avgRating, Long reviewCount) {
        return ProductDetailResponse.builder()
                .id(product.getId())
                .categoryId(product.getCategory().getId())
                .categoryCode(product.getCategory().getCode())
                .categoryName(product.getCategory().getName())
                .name(product.getName())
                .brand(product.getBrand())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .status(product.getStatus())
                .imageUrl(product.getImageUrl())
                .description(product.getDescription())
                .color(product.getColor())
                .specs(product.getSpecs() != null ? product.getSpecs() : Collections.emptyMap())
                .avgRating(avgRating)
                .reviewCount(reviewCount)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
