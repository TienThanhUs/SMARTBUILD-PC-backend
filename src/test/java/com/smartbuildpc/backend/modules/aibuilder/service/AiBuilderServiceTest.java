package com.smartbuildpc.backend.modules.aibuilder.service;

import com.smartbuildpc.backend.modules.aibuilder.dto.BuildPcRequest;
import com.smartbuildpc.backend.modules.aibuilder.dto.BuildPcResponse;
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiBuilderServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private GeminiLlmProvider geminiLlmProvider;

    @Mock
    private AiRateLimiter rateLimiter;

    private CompatibilityRuleEngine ruleEngine;
    private AiBuilderService aiBuilderService;
    private List<Product> catalog;

    @BeforeEach
    void setUp() {
        ruleEngine = new CompatibilityRuleEngine();
        aiBuilderService = new AiBuilderService(productRepository, ruleEngine, geminiLlmProvider, rateLimiter);
        doNothing().when(rateLimiter).checkRateLimit(any());

        catalog = List.of(
                part(1L, "CPU", "Intel Core i5-13400F", 4_890_000, Map.of("socket", "LGA1700", "tdp", 65)),
                part(2L, "MAINBOARD", "MSI B760 DDR5", 3_990_000, Map.of("socket", "LGA1700", "ramType", "DDR5", "formFactor", "ATX")),
                part(3L, "MAINBOARD", "MSI B450M DDR4", 1_390_000, Map.of("socket", "AM4", "ramType", "DDR4", "formFactor", "Micro-ATX")),
                part(4L, "RAM", "Corsair 32GB DDR5", 2_890_000, Map.of("ramType", "DDR5")),
                part(5L, "GPU", "RTX 4060 Ti 8GB", 10_490_000, Map.of("lengthMm", 281, "recommendedPsuWattage", 550)),
                part(6L, "PSU", "MSI MAG A650BN 650W", 1_290_000, Map.of("wattage", 650)),
                part(7L, "STORAGE", "Kingston NV2 500GB", 990_000, Map.of("interface", "NVMe")),
                part(8L, "CASE", "NZXT H9 Flow White", 3_990_000, Map.of("supportedMotherboards", List.of("ATX", "Micro-ATX"), "maxGpuLengthMm", 435)),
                part(9L, "COOLER", "Thermalright 360 ARGB", 1_390_000, Map.of("supportedSockets", List.of("LGA1700", "AM5"), "maxTdpSupport", 250))
        );
        when(productRepository.findAllActiveInStockWithCategory()).thenReturn(catalog);
    }

    @Test
    @DisplayName("LLM trả về 8 linh kiện tương thích trong ngân sách -> dùng kết quả LLM (fallbackUsed=false)")
    void given_validLlmSuggestion_whenBuildPc_thenReturnsLlmBuildWithoutFallback() {
        Map<String, Long> llmSlots = Map.of(
                "CPU", 1L,
                "MAINBOARD", 2L,
                "RAM", 4L,
                "GPU", 5L,
                "PSU", 6L,
                "STORAGE", 7L,
                "CASE", 8L,
                "COOLER", 9L
        );
        when(geminiLlmProvider.suggestBuild(any(), anyList()))
                .thenReturn(Optional.of(new GeminiLlmProvider.LlmBuildSuggestion(llmSlots, "Cấu hình tối ưu từ Gemini.")));

        BuildPcRequest request = BuildPcRequest.builder()
                .userPrompt("Gaming 2K mượt mà")
                .maxBudget(BigDecimal.valueOf(35_000_000))
                .purpose("Gaming")
                .build();

        BuildPcResponse response = aiBuilderService.buildPc(request, "127.0.0.1");

        assertFalse(response.isFallbackUsed());
        assertEquals("PASS", response.getCompatibilityCheck());
        assertEquals("Cấu hình tối ưu từ Gemini.", response.getAiExplanation());
        assertEquals(8, response.getComponents().size());
        assertEquals(2L, response.getComponents().get("MAINBOARD").getId());
    }

    @Test
    @DisplayName("LLM gợi ý lệch socket (LGA1700 + AM4) -> tự động fallback rule-based tương thích (fallbackUsed=true)")
    void given_incompatibleLlmSuggestion_whenBuildPc_thenFallsBackToRuleBasedBuild() {
        Map<String, Long> badSlots = Map.of(
                "CPU", 1L,
                "MAINBOARD", 3L, // AM4 vs LGA1700
                "RAM", 4L,
                "GPU", 5L,
                "PSU", 6L,
                "STORAGE", 7L,
                "CASE", 8L,
                "COOLER", 9L
        );
        when(geminiLlmProvider.suggestBuild(any(), anyList()))
                .thenReturn(Optional.of(new GeminiLlmProvider.LlmBuildSuggestion(badSlots, "Bad LLM pick")));

        BuildPcRequest request = BuildPcRequest.builder()
                .userPrompt("Gaming 2K mượt mà")
                .maxBudget(BigDecimal.valueOf(35_000_000))
                .purpose("Gaming")
                .build();

        BuildPcResponse response = aiBuilderService.buildPc(request, "127.0.0.1");

        assertTrue(response.isFallbackUsed());
        assertEquals("PASS", response.getCompatibilityCheck());
        assertEquals(8, response.getComponents().size());
        assertEquals(2L, response.getComponents().get("MAINBOARD").getId());
    }

    @Test
    @DisplayName("Không có GEMINI_API_KEY / LLM trả rỗng -> fallback rule-based chạy ổn định (fallbackUsed=true)")
    void given_emptyLlmSuggestion_whenBuildPc_thenUsesFallbackBuild() {
        when(geminiLlmProvider.suggestBuild(any(), anyList())).thenReturn(Optional.empty());

        BuildPcRequest request = BuildPcRequest.builder()
                .userPrompt("Gaming 2K mượt mà")
                .maxBudget(BigDecimal.valueOf(35_000_000))
                .purpose("Gaming")
                .build();

        BuildPcResponse response = aiBuilderService.buildPc(request, "127.0.0.1");

        assertTrue(response.isFallbackUsed());
        assertEquals("PASS", response.getCompatibilityCheck());
        assertEquals(8, response.getComponents().size());
    }

    private Product part(Long id, String categoryCode, String name, long price, Map<String, Object> specs) {
        return Product.builder()
                .id(id)
                .category(Category.builder().id(id).code(categoryCode).name(categoryCode).build())
                .name(name)
                .price(BigDecimal.valueOf(price))
                .stockQuantity(10)
                .status(ProductStatus.ACTIVE)
                .specs(specs)
                .build();
    }
}
