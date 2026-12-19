package com.smartbuildpc.backend.modules.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailResponse {

    private ProductInfoDto productInfo;
    private Map<String, Object> specs;
    private List<ReviewSummaryDto> reviews;
}
