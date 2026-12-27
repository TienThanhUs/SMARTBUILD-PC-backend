package com.smartbuildpc.backend.modules.admin.dto;

import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminProductDeleteResponse {

    private Long id;
    private boolean softDeleted;
    private ProductStatus status;
    private String message;
}
