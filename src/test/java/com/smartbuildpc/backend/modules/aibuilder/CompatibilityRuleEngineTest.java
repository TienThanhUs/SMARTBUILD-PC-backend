package com.smartbuildpc.backend.modules.aibuilder;

import com.smartbuildpc.backend.modules.aibuilder.service.CompatibilityRuleEngine;
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CompatibilityRuleEngineTest {

    private final CompatibilityRuleEngine engine = new CompatibilityRuleEngine();

    @Test
    void compatibleEightPartBuildPassesAllRules() {
        List<Product> build = List.of(
                part("CPU", Map.of("socket", "LGA1700", "tdp", 65, "ramSupport", List.of("DDR4", "DDR5"))),
                part("MAINBOARD", Map.of("socket", "LGA1700", "ramType", "DDR5", "formFactor", "Micro-ATX")),
                part("RAM", Map.of("ramType", "DDR5")),
                part("GPU", Map.of("lengthMm", 242, "recommendedPsuWattage", 650)),
                part("PSU", Map.of("wattage", 650)),
                part("STORAGE", Map.of("capacityGb", 1000)),
                part("CASE", Map.of("supportedMotherboards", List.of("Micro-ATX", "Mini-ITX"), "maxGpuLengthMm", 330, "maxCpuCoolerHeightMm", 161)),
                part("COOLER", Map.of("supportedSockets", List.of("LGA1700", "AM5"), "maxTdpSupport", 220, "heightMm", 155))
        );

        CompatibilityRuleEngine.EvaluationResult res = engine.evaluate(build);
        assertTrue(res.compatible(), () -> "Expected compatible, got: " + res.warnings());
        assertTrue(res.warnings().isEmpty());
        assertEquals(315, res.estimatedWattage()); // 65 (CPU) + 150 (est GPU) + 100 = 315W
    }

    @Test
    void detectsSocketRamCaseGpuCoolerAndPsuConflicts() {
        List<Product> badBuild = List.of(
                part("CPU", Map.of("socket", "LGA1700", "tdp", 125)),
                part("MAINBOARD", Map.of("socket", "AM5", "ramType", "DDR5", "formFactor", "ATX")),
                part("RAM", Map.of("ramType", "DDR4")),
                part("GPU", Map.of("lengthMm", 348, "tdp", 285)),
                part("PSU", Map.of("wattage", 500)),
                part("CASE", Map.of("supportedMotherboards", List.of("Micro-ATX"), "maxGpuLengthMm", 320)),
                part("COOLER", Map.of("supportedSockets", List.of("AM4"), "maxTdpSupport", 95))
        );

        CompatibilityRuleEngine.EvaluationResult res = engine.evaluate(badBuild);
        assertFalse(res.compatible());
        assertTrue(res.warnings().size() >= 6, () -> "Expected >= 6 warnings, got: " + res.warnings());
    }

    private Product part(String categoryCode, Map<String, Object> specs) {
        Category cat = Category.builder().code(categoryCode).name(categoryCode).build();
        return Product.builder()
                .category(cat)
                .name("Test " + categoryCode)
                .price(new BigDecimal("1000000"))
                .stockQuantity(10)
                .status(ProductStatus.ACTIVE)
                .specs(specs)
                .build();
    }
}
