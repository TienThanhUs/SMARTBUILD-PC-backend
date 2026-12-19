package com.smartbuildpc.backend.modules.aibuilder.service;

import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CompatibilityRuleEngine {

    private static final int BASE_SYSTEM_OVERHEAD_WATT = 100;
    private static final int DEFAULT_CPU_TDP = 65;
    private static final int DEFAULT_GPU_ESTIMATED_TDP = 150;

    public record EvaluationResult(
            boolean compatible,
            List<String> warnings,
            int estimatedWattage
    ) {
    }

    public EvaluationResult evaluate(Collection<Product> products) {
        List<String> warnings = new ArrayList<>();
        Map<String, Product> byCategory = new LinkedHashMap<>();

        for (Product product : products) {
            if (product.getStatus() != ProductStatus.ACTIVE || product.getStockQuantity() <= 0) {
                warnings.add(String.format(
                        "Linh kiện '%s' hiện không khả dụng (trạng thái: %s, tồn kho: %d).",
                        product.getName(), product.getStatus(), product.getStockQuantity()
                ));
            }
            String categoryCode = product.getCategory().getCode().toUpperCase(Locale.ROOT);
            byCategory.putIfAbsent(categoryCode, product);
        }

        Product cpu = byCategory.get("CPU");
        Product mainboard = byCategory.get("MAINBOARD");
        Product ram = byCategory.get("RAM");
        Product gpu = byCategory.get("GPU");
        Product psu = byCategory.get("PSU");
        Product pcCase = byCategory.get("CASE");
        Product cooler = byCategory.get("COOLER");

        // 1. CPU & Mainboard socket
        String cpuSocket = getString(cpu, "socket");
        String moboSocket = getString(mainboard, "socket");
        if (cpuSocket != null && moboSocket != null && !cpuSocket.equalsIgnoreCase(moboSocket)) {
            warnings.add(String.format(
                    "Lệch Socket: CPU dùng %s nhưng Mainboard dùng %s.", cpuSocket, moboSocket
            ));
        }

        // 2. Mainboard & RAM type (+ CPU ramSupport if available)
        String moboRamType = getString(mainboard, "ramType");
        String ramType = getString(ram, "ramType");
        if (moboRamType != null && ramType != null && !moboRamType.equalsIgnoreCase(ramType)) {
            warnings.add(String.format(
                    "Sai chuẩn RAM: Mainboard hỗ trợ %s nhưng RAM là %s.", moboRamType, ramType
            ));
        }
        List<String> cpuRamSupport = getStringList(cpu, "ramSupport");
        if (ramType != null && !cpuRamSupport.isEmpty() && !containsIgnoreCase(cpuRamSupport, ramType)) {
            warnings.add(String.format(
                    "CPU không hỗ trợ chuẩn RAM %s (hỗ trợ: %s).", ramType, String.join(", ", cpuRamSupport)
            ));
        }

        // 3. Case & Mainboard formFactor
        String moboFormFactor = getString(mainboard, "formFactor");
        if (pcCase != null && moboFormFactor != null) {
            List<String> supportedMobos = getStringList(pcCase, "supportedMotherboards");
            if (!supportedMobos.isEmpty()) {
                if (!containsIgnoreCase(supportedMobos, moboFormFactor)) {
                    warnings.add(String.format(
                            "Kích thước Mainboard (%s) không vừa Case (hỗ trợ: %s).",
                            moboFormFactor, String.join(", ", supportedMobos)
                    ));
                }
            } else {
                String caseFormFactor = getString(pcCase, "formFactor");
                if (caseFormFactor != null && formFactorRank(moboFormFactor) > formFactorRank(caseFormFactor)) {
                    warnings.add(String.format(
                            "Mainboard %s lớn hơn chuẩn tối đa của Case (%s).", moboFormFactor, caseFormFactor
                    ));
                }
            }
        }

        // 4. GPU length <= Case maxGpuLengthMm
        Integer gpuLength = getInt(gpu, "lengthMm", "gpuLengthMm");
        Integer caseMaxGpu = getInt(pcCase, "maxGpuLengthMm", "caseMaxGpuLengthMm");
        if (gpuLength != null && caseMaxGpu != null && gpuLength > caseMaxGpu) {
            warnings.add(String.format(
                    "Card đồ họa dài %dmm vượt quá giới hạn %dmm của Case.", gpuLength, caseMaxGpu
            ));
        }

        // 5. Cooler socket, TDP & height
        if (cooler != null) {
            List<String> coolerSockets = getStringList(cooler, "supportedSockets", "sockets");
            if (cpuSocket != null && !coolerSockets.isEmpty() && !containsIgnoreCase(coolerSockets, cpuSocket)) {
                warnings.add(String.format(
                        "Tản nhiệt không hỗ trợ Socket %s của CPU.", cpuSocket
                ));
            }
            Integer cpuTdpVal = getInt(cpu, "tdp");
            Integer coolerMaxTdp = getInt(cooler, "maxTdpSupport");
            if (cpuTdpVal != null && coolerMaxTdp != null && coolerMaxTdp < cpuTdpVal) {
                warnings.add(String.format(
                        "Tản nhiệt hỗ trợ tối đa %dW, thấp hơn TDP %dW của CPU.", coolerMaxTdp, cpuTdpVal
                ));
            }
            Integer coolerHeight = getInt(cooler, "heightMm");
            Integer caseMaxCooler = getInt(pcCase, "maxCpuCoolerHeightMm");
            if (coolerHeight != null && caseMaxCooler != null && coolerHeight > caseMaxCooler) {
                warnings.add(String.format(
                        "Chiều cao tản nhiệt (%dmm) vượt quá giới hạn %dmm của Case.", coolerHeight, caseMaxCooler
                ));
            }
        }

        // 6. PSU wattage rule
        int cpuTdp = cpu != null ? nonNullOrDefault(getInt(cpu, "tdp"), DEFAULT_CPU_TDP) : 0;
        Integer gpuTdp = getInt(gpu, "tdp");
        Integer gpuRecommendedPsu = getInt(gpu, "recommendedPsuWattage");

        int gpuDraw = 0;
        if (gpu != null) {
            gpuDraw = gpuTdp != null ? gpuTdp : DEFAULT_GPU_ESTIMATED_TDP;
        }

        int estimatedWattage = cpuTdp + gpuDraw + BASE_SYSTEM_OVERHEAD_WATT;
        int requiredPsuWattage = (int) Math.ceil(estimatedWattage * 1.2);
        if (gpuTdp == null && gpuRecommendedPsu != null) {
            requiredPsuWattage = Math.max(requiredPsuWattage, gpuRecommendedPsu);
        }

        if (psu != null) {
            Integer psuWattage = getInt(psu, "wattage", "psuWattage");
            if (psuWattage != null && psuWattage < requiredPsuWattage) {
                warnings.add(String.format(
                        "Nguồn PSU %dW không đủ tải (yêu cầu tối thiểu %dW cho cấu hình ước tính %dW).",
                        psuWattage, requiredPsuWattage, estimatedWattage
                ));
            }
        }

        return new EvaluationResult(warnings.isEmpty(), warnings, estimatedWattage);
    }

    private int nonNullOrDefault(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }

    private int formFactorRank(String formFactor) {
        String normalized = formFactor.toUpperCase(Locale.ROOT);
        if (normalized.contains("MINI-ITX")) return 1;
        if (normalized.contains("MICRO-ATX") || normalized.contains("M-ATX")) return 2;
        if (normalized.contains("E-ATX")) return 4;
        if (normalized.contains("ATX")) return 3;
        return 2;
    }

    private boolean containsIgnoreCase(List<String> list, String target) {
        return list.stream().anyMatch(item -> item.equalsIgnoreCase(target));
    }

    private String getString(Product product, String... keys) {
        if (product == null || product.getSpecs() == null) return null;
        for (String key : keys) {
            Object val = product.getSpecs().get(key);
            if (val != null && !val.toString().isBlank()) {
                return val.toString().trim();
            }
        }
        return null;
    }

    private Integer getInt(Product product, String... keys) {
        if (product == null || product.getSpecs() == null) return null;
        for (String key : keys) {
            Object val = product.getSpecs().get(key);
            if (val instanceof Number num) {
                return num.intValue();
            }
            if (val != null) {
                try {
                    return Integer.parseInt(val.toString().trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }

    private List<String> getStringList(Product product, String... keys) {
        if (product == null || product.getSpecs() == null) return List.of();
        for (String key : keys) {
            Object val = product.getSpecs().get(key);
            if (val instanceof Collection<?> col) {
                List<String> res = new ArrayList<>();
                for (Object item : col) {
                    if (item != null && !item.toString().isBlank()) {
                        res.add(item.toString().trim());
                    }
                }
                return res;
            }
        }
        return List.of();
    }
}
