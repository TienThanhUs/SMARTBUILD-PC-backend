package com.smartbuildpc.backend.modules.aibuilder.dto;

import com.smartbuildpc.backend.modules.product.dto.ProductSummaryDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BuildPcResponse {

    private BigDecimal totalPrice;
    private int estimatedWattage;
    private String compatibilityCheck;
    private boolean fallbackUsed;
    private Map<String, ProductSummaryDto> components;
    private List<String> warnings;
    private String aiExplanation;
}
