package com.smartbuildpc.backend.modules.staff.dto;

import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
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
public class StaffInventoryItemResponse {

    private Long id;
    private Long productId;
    private String name;
    private String brand;
    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private BigDecimal price;
    private Integer stock;
    private Integer stockQuantity;
    private ProductStatus status;
    private String imageUrl;
    private Instant updatedAt;

    public static StaffInventoryItemResponse from(Product product) {
        return StaffInventoryItemResponse.builder()
                .id(product.getId())
                .productId(product.getId())
                .name(product.getName())
                .brand(product.getBrand())
                .categoryId(product.getCategory().getId())
                .categoryCode(product.getCategory().getCode())
                .categoryName(product.getCategory().getName())
                .price(product.getPrice())
                .stock(product.getStockQuantity())
                .stockQuantity(product.getStockQuantity())
                .status(product.getStatus())
                .imageUrl(product.getImageUrl())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
