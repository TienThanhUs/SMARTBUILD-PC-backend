package com.smartbuildpc.backend.modules.aibuilder;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AiBuilderIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Happy: POST /api/v1/ai/build-pc tạo cấu hình 8 món tương thích trong ngân sách 30 triệu (fallback rule-based)")
    void given_validBudgetAndPrompt_whenBuildPc_thenReturns8CompatiblePartsWithinBudget() throws Exception {
        String body = """
                {
                  "userPrompt": "Build PC chơi game 2K mượt mà, ưu tiên hiệu năng GPU",
                  "maxBudget": 30000000,
                  "purpose": "Gaming 2K / Stream",
                  "preferredColor": "BLACK"
                }
                """;

        mockMvc.perform(post("/api/v1/ai/build-pc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compatibilityCheck").value("PASS"))
                .andExpect(jsonPath("$.totalPrice", lessThanOrEqualTo(30000000.0)))
                .andExpect(jsonPath("$.estimatedWattage", greaterThan(100)))
                .andExpect(jsonPath("$.components.CPU").exists())
                .andExpect(jsonPath("$.components.MAINBOARD").exists())
                .andExpect(jsonPath("$.components.RAM").exists())
                .andExpect(jsonPath("$.components.GPU").exists())
                .andExpect(jsonPath("$.components.PSU").exists())
                .andExpect(jsonPath("$.components.STORAGE").exists())
                .andExpect(jsonPath("$.components.CASE").exists())
                .andExpect(jsonPath("$.components.COOLER").exists());
    }

    @Test
    @DisplayName("Edge: Ngân sách tối thiểu 5 triệu không đủ 8 món trả về 422 AI_BUILD_INFEASIBLE")
    void given_tooLowBudget_whenBuildPc_thenReturns422Infeasible() throws Exception {
        String body = """
                {
                  "userPrompt": "Build PC văn phòng giá rẻ nhất",
                  "maxBudget": 5000000,
                  "purpose": "Văn phòng"
                }
                """;

        mockMvc.perform(post("/api/v1/ai/build-pc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("AI_BUILD_INFEASIBLE"));
    }

    @Test
    @DisplayName("Validation: Prompt rỗng hoặc ngân sách < 5 triệu trả về 400 VALIDATION_ERROR")
    void given_invalidInput_whenBuildPc_thenReturns400() throws Exception {
        String body = """
                {
                  "userPrompt": "",
                  "maxBudget": 1000000,
                  "purpose": "Gaming"
                }
                """;

        mockMvc.perform(post("/api/v1/ai/build-pc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("Happy & Conflict: POST /api/v1/ai/check-compatibility phát hiện đúng cấu hình khớp và lệch Socket")
    void given_componentIds_whenCheckCompatibility_thenDetectsPassAndConflict() throws Exception {
        // Compatible: CPU #3 (i5-13400F LGA1700) + Mainboard #11 (B760 DDR5 ATX) + RAM #22 (DDR5) + GPU #28 + PSU #35 + SSD #44 + Case #48 + Cooler #55
        mockMvc.perform(post("/api/v1/ai/check-compatibility")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"componentIds\": [3, 11, 22, 28, 35, 44, 48, 55]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isCompatible").value(true))
                .andExpect(jsonPath("$.warnings", hasSize(0)))
                .andExpect(jsonPath("$.totalWattage", greaterThan(100)));

        // Incompatible: CPU #3 (LGA1700) + Mainboard #14 (AM4) + RAM #22 (DDR5 vs DDR4)
        mockMvc.perform(post("/api/v1/ai/check-compatibility")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"componentIds\": [3, 14, 22]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isCompatible").value(false))
                .andExpect(jsonPath("$.warnings", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    @DisplayName("Error: ID không tồn tại khi check compatibility trả về 404 RESOURCE_NOT_FOUND")
    void given_nonExistentComponentId_whenCheckCompatibility_thenReturns404() throws Exception {
        mockMvc.perform(post("/api/v1/ai/check-compatibility")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"componentIds\": [1, 99999]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));
    }
}
