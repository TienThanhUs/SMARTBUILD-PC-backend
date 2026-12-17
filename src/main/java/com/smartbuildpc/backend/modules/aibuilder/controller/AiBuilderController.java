package com.smartbuildpc.backend.modules.aibuilder.controller;

import com.smartbuildpc.backend.modules.aibuilder.dto.BuildPcRequest;
import com.smartbuildpc.backend.modules.aibuilder.dto.BuildPcResponse;
import com.smartbuildpc.backend.modules.aibuilder.dto.CheckCompatibilityRequest;
import com.smartbuildpc.backend.modules.aibuilder.dto.CheckCompatibilityResponse;
import com.smartbuildpc.backend.modules.aibuilder.service.AiBuilderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Tag(name = "AI Smart PC Builder", description = "Gợi ý cấu hình PC bằng AI & Kiểm tra tương thích phần cứng")
public class AiBuilderController {

    private final AiBuilderService aiBuilderService;

    @PostMapping("/build-pc")
    @Operation(summary = "Tự động gợi ý cấu hình PC tương thích 100% theo ngân sách & nhu cầu")
    public ResponseEntity<BuildPcResponse> buildPc(
            @Valid @RequestBody BuildPcRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = extractClientIp(httpRequest);
        return ResponseEntity.ok(aiBuilderService.buildPc(request, clientIp));
    }

    @PostMapping("/check-compatibility")
    @Operation(summary = "Kiểm tra tương thích phần cứng của danh sách linh kiện")
    public ResponseEntity<CheckCompatibilityResponse> checkCompatibility(
            @Valid @RequestBody CheckCompatibilityRequest request
    ) {
        return ResponseEntity.ok(aiBuilderService.checkCompatibility(request));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
