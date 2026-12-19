package com.smartbuildpc.backend.modules.product.dto;

import com.smartbuildpc.backend.modules.product.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductInfoDto {

    private Long id;
    private String name;
    private String brand;
    private String categoryCode;
    private String categoryName;
    private BigDecimal price;
    private Integer stockQuantity;
    private String status;
    private String imageUrl;
    private String description;
    private String color;
    private Instant createdAt;

    public static ProductInfoDto from(Product product) {
        return ProductInfoDto.builder()
                .id(product.getId())
                .name(product.getName())
                .brand(product.getBrand())
                .categoryCode(product.getCategory().getCode())
                .categoryName(product.getCategory().getName())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .status(product.getStatus().name())
                .imageUrl(product.getImageUrl())
                .description(product.getDescription())
                .color(product.getColor())
                .createdAt(product.getCreatedAt())
                .build();
    }
}
