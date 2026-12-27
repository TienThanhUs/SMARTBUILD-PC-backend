package com.smartbuildpc.backend.modules.admin.dto;

import com.smartbuildpc.backend.modules.product.entity.Category;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCategoryResponse {

    private Long id;
    private String code;
    private String name;
    private String description;
    private long productCount;

    public static AdminCategoryResponse from(Category category, long productCount) {
        return AdminCategoryResponse.builder()
                .id(category.getId())
                .code(category.getCode())
                .name(category.getName())
                .description(category.getDescription())
                .productCount(productCount)
                .build();
    }
}
