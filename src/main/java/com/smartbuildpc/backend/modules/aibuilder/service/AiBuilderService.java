package com.smartbuildpc.backend.modules.aibuilder.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.aibuilder.dto.BuildPcRequest;
import com.smartbuildpc.backend.modules.aibuilder.dto.BuildPcResponse;
import com.smartbuildpc.backend.modules.aibuilder.dto.CheckCompatibilityRequest;
import com.smartbuildpc.backend.modules.aibuilder.dto.CheckCompatibilityResponse;
import com.smartbuildpc.backend.modules.product.dto.ProductSummaryDto;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiBuilderService {

    private static final List<String> REQUIRED_SLOTS = List.of(
            "CPU", "MAINBOARD", "RAM", "GPU", "PSU", "STORAGE", "CASE", "COOLER"
    );

    private final ProductRepository productRepository;
    private final CompatibilityRuleEngine ruleEngine;
    private final GeminiLlmProvider geminiLlmProvider;
    private final AiRateLimiter rateLimiter;

    @Transactional(readOnly = true)
    public BuildPcResponse buildPc(BuildPcRequest request, String clientIp) {
        rateLimiter.checkRateLimit(clientIp);

        List<Product> activeInStock = productRepository.findAllActiveInStockWithCategory();
        Map<Long, Product> productById = activeInStock.stream()
                .collect(Collectors.toMap(Product::getId, p -> p));

        List<Product> affordableCandidates = activeInStock.stream()
                .filter(p -> p.getPrice().compareTo(request.getMaxBudget()) <= 0)
                .toList();

        // 1. Try LLM first, then strictly validate through CompatibilityRuleEngine
        Optional<GeminiLlmProvider.LlmBuildSuggestion> llmSuggestion =
                geminiLlmProvider.suggestBuild(request, affordableCandidates);

        if (llmSuggestion.isPresent()) {
            Map<String, Product> selected = mapAndValidateLlmSelection(
                    llmSuggestion.get().slotProductIds(),
                    productById,
                    request.getMaxBudget()
            );
            if (selected != null) {
                CompatibilityRuleEngine.EvaluationResult eval = ruleEngine.evaluate(selected.values());
                if (eval.compatible()) {
                    return toBuildResponse(selected, eval, false, llmSuggestion.get().rationale());
                }
            }
        }

        // 2. Deterministic rule-based fallback
        Map<String, Product> fallbackBuild = solveFallbackBuild(activeInStock, request.getMaxBudget(), request.getPreferredColor());
        if (fallbackBuild == null) {
            throw new BusinessException(
                    ErrorCode.AI_BUILD_INFEASIBLE,
                    "Không thể lắp cấu hình 8 linh kiện tương thích trong ngân sách " + request.getMaxBudget().toPlainString() + " VNĐ."
            );
        }

        CompatibilityRuleEngine.EvaluationResult eval = ruleEngine.evaluate(fallbackBuild.values());
        String explanation = String.format(
                "Cấu hình được tối ưu tự động theo bộ quy tắc tương thích phần cứng cho mục đích '%s' trong ngân sách.",
                request.getPurpose()
        );
        return toBuildResponse(fallbackBuild, eval, true, explanation);
    }

    @Transactional(readOnly = true)
    public CheckCompatibilityResponse checkCompatibility(CheckCompatibilityRequest request) {
        List<Long> uniqueIds = new LinkedHashSet<>(request.getComponentIds()).stream().toList();
        List<Product> products = productRepository.findAllWithCategoryByIdIn(uniqueIds);

        if (products.size() != uniqueIds.size()) {
            Set<Long> foundIds = products.stream().map(Product::getId).collect(Collectors.toSet());
            List<Long> missingIds = uniqueIds.stream().filter(id -> !foundIds.contains(id)).toList();
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND,
                    "Không tìm thấy linh kiện với ID: " + missingIds
            );
        }

        CompatibilityRuleEngine.EvaluationResult eval = ruleEngine.evaluate(products);
        return CheckCompatibilityResponse.builder()
                .isCompatible(eval.compatible())
                .warnings(eval.warnings())
                .totalWattage(eval.estimatedWattage())
                .build();
    }

    private Map<String, Product> mapAndValidateLlmSelection(
            Map<String, Long> slotIds,
            Map<Long, Product> activeById,
            BigDecimal maxBudget
    ) {
        Map<String, Product> selected = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;

        for (String slot : REQUIRED_SLOTS) {
            Long id = slotIds.get(slot);
            Product p = id != null ? activeById.get(id) : null;
            if (p == null) {
                return null;
            }
            if (!slot.equalsIgnoreCase(p.getCategory().getCode())) {
                return null;
            }
            selected.put(slot, p);
            total = total.add(p.getPrice());
        }

        if (total.compareTo(maxBudget) > 0) {
            return null;
        }
        return selected;
    }

    private Map<String, Product> solveFallbackBuild(
            List<Product> activeInStock,
            BigDecimal maxBudget,
            String preferredColor
    ) {
        Map<String, List<Product>> byCat = activeInStock.stream()
                .collect(Collectors.groupingBy(p -> p.getCategory().getCode().toUpperCase(Locale.ROOT)));

        for (String slot : REQUIRED_SLOTS) {
            if (!byCat.containsKey(slot) || byCat.get(slot).isEmpty()) {
                return null;
            }
        }

        // Start with the cheapest valid baseline per slot, then upgrade toward maxBudget
        Comparator<Product> byPriceAsc = Comparator.comparing(Product::getPrice);
        List<Product> cpus = sorted(byCat.get("CPU"), byPriceAsc);
        List<Product> mobos = sorted(byCat.get("MAINBOARD"), byPriceAsc);
        List<Product> rams = sorted(byCat.get("RAM"), byPriceAsc);
        List<Product> gpus = sorted(byCat.get("GPU"), byPriceAsc);
        List<Product> psus = sorted(byCat.get("PSU"), byPriceAsc);
        List<Product> storages = sorted(byCat.get("STORAGE"), byPriceAsc);
        List<Product> cases = sorted(byCat.get("CASE"), byPriceAsc);
        List<Product> coolers = sorted(byCat.get("COOLER"), byPriceAsc);

        Map<String, Product> bestBuild = null;
        BigDecimal bestPrice = BigDecimal.ZERO;

        // First find the highest-value compatible build within maxBudget
        // Iterate from higher-tier GPUs/CPUs down or cheapest-first depending on budget
        List<Product> gpusDesc = gpus.reversed();
        List<Product> cpusDesc = cpus.reversed();

        for (Product gpu : gpusDesc) {
            if (gpu.getPrice().compareTo(maxBudget) >= 0) continue;
            for (Product cpu : cpusDesc) {
                if (gpu.getPrice().add(cpu.getPrice()).compareTo(maxBudget) >= 0) continue;
                for (Product mobo : mobos) {
                    for (Product ram : rams) {
                        for (Product psu : psus) {
                            for (Product pcCase : cases) {
                                Product storage = pickPreferred(storages, preferredColor);
                                for (Product cooler : coolers) {
                                    Map<String, Product> candidate = new LinkedHashMap<>();
                                    candidate.put("CPU", cpu);
                                    candidate.put("MAINBOARD", mobo);
                                    candidate.put("RAM", ram);
                                    candidate.put("GPU", gpu);
                                    candidate.put("PSU", psu);
                                    candidate.put("STORAGE", storage);
                                    candidate.put("CASE", pcCase);
                                    candidate.put("COOLER", cooler);

                                    BigDecimal price = sumPrice(candidate);
                                    if (price.compareTo(maxBudget) > 0) {
                                        continue;
                                    }
                                    if (price.compareTo(bestPrice) <= 0 && bestBuild != null) {
                                        continue;
                                    }
                                    if (ruleEngine.evaluate(candidate.values()).compatible()) {
                                        bestBuild = candidate;
                                        bestPrice = price;
                                        // Good enough if within 92% of budget
                                        if (bestPrice.compareTo(maxBudget.multiply(new BigDecimal("0.92"))) >= 0) {
                                            return bestBuild;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return bestBuild;
    }

    private List<Product> sorted(List<Product> list, Comparator<Product> comparator) {
        return list.stream().sorted(comparator).toList();
    }

    private Product pickPreferred(List<Product> items, String preferredColor) {
        if (preferredColor != null && !preferredColor.isBlank()) {
            for (Product item : items) {
                if (preferredColor.equalsIgnoreCase(item.getColor())
                        || item.getName().toLowerCase(Locale.ROOT).contains(preferredColor.toLowerCase(Locale.ROOT))) {
                    return item;
                }
            }
        }
        return items.get(0);
    }

    private BigDecimal sumPrice(Map<String, Product> build) {
        return build.values().stream()
                .map(Product::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BuildPcResponse toBuildResponse(
            Map<String, Product> selected,
            CompatibilityRuleEngine.EvaluationResult eval,
            boolean fallbackUsed,
            String explanation
    ) {
        Map<String, ProductSummaryDto> componentDtos = new LinkedHashMap<>();
        selected.forEach((slot, product) -> componentDtos.put(slot, ProductSummaryDto.from(product)));

        return BuildPcResponse.builder()
                .totalPrice(sumPrice(selected))
                .estimatedWattage(eval.estimatedWattage())
                .compatibilityCheck("PASS")
                .fallbackUsed(fallbackUsed)
                .components(componentDtos)
                .warnings(eval.warnings())
                .aiExplanation(explanation)
                .build();
    }
}
