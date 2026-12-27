package com.smartbuildpc.backend.modules.staff.dto;

import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdjustStockResponse {

    private Long productId;
    private String name;
    private Integer previousStock;
    private Integer stock;
    private Integer stockQuantity;
    private Integer change;
    private String reason;
    private ProductStatus status;
    private Instant updatedAt;
}
