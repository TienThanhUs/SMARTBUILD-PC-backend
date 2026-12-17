package com.smartbuildpc.backend.modules.product.dto;

import com.smartbuildpc.backend.modules.product.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSummaryDto {

    private Long id;
    private String name;
    private String brand;
    private String categoryCode;
    private String categoryName;
    private BigDecimal price;
    private Integer stockQuantity;
    private String status;
    private String imageUrl;
    private String color;
    private Map<String, Object> specs;

    public static ProductSummaryDto from(Product product) {
        return ProductSummaryDto.builder()
                .id(product.getId())
                .name(product.getName())
                .brand(product.getBrand())
                .categoryCode(product.getCategory().getCode())
                .categoryName(product.getCategory().getName())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .status(product.getStatus().name())
                .imageUrl(product.getImageUrl())
                .color(product.getColor())
                .specs(product.getSpecs())
                .build();
    }
}
