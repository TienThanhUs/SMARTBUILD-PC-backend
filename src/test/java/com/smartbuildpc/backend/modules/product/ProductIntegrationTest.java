package com.smartbuildpc.backend.modules.product;

import com.smartbuildpc.backend.common.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Happy: GET /api/v1/products mặc định trả về 60 sản phẩm seed và phân trang đúng")
    void given_seededCatalog_whenGetProductsDefault_thenReturns60TotalAnd12PerPage() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", is(60)))
                .andExpect(jsonPath("$.totalPages", is(5)))
                .andExpect(jsonPath("$.products", hasSize(12)));
    }

    @Test
    @DisplayName("Happy: Lọc theo category=CPU và socket=LGA1700 từ JSONB specs")
    void given_categoryAndSocket_whenGetProducts_thenFiltersCorrectly() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("category", "CPU")
                        .param("socket", "LGA1700"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", greaterThan(0)))
                .andExpect(jsonPath("$.products[*].categoryCode", everyItem(is("CPU"))))
                .andExpect(jsonPath("$.products[*].specs.socket", everyItem(is("LGA1700"))));
    }

    @Test
    @DisplayName("Happy: Lọc theo category=STORAGE trả về đúng 7 sản phẩm SSD")
    void given_storageCategory_whenGetProducts_thenReturns7Items() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("category", "STORAGE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", is(7)))
                .andExpect(jsonPath("$.products", hasSize(7)));
    }

    @Test
    @DisplayName("Happy: Lọc theo keyword, minPrice, maxPrice và sắp xếp giá giảm dần")
    void given_keywordAndPriceRange_whenGetProducts_thenReturnsMatchingSortedItems() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "RTX 4060")
                        .param("minPrice", "7000000")
                        .param("maxPrice", "15000000")
                        .param("sortBy", "price")
                        .param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", greaterThan(0)))
                .andExpect(jsonPath("$.products[0].name", notNullValue()));
    }

    @Test
    @DisplayName("Lỗi: Tham số lọc/phân trang không hợp lệ trả về 400 VALIDATION_ERROR")
    void given_invalidQueryParams_whenGetProducts_thenReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("minPrice", "5000000")
                        .param("maxPrice", "1000000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VALIDATION_ERROR")));

        mockMvc.perform(get("/api/v1/products")
                        .param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VALIDATION_ERROR")));
    }

    @Test
    @DisplayName("Happy: GET /api/v1/products/{id} trả về 200 với productInfo, specs và reviews")
    void given_existingProductId_whenGetDetail_thenReturns200() throws Exception {
        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productInfo.id", is(1)))
                .andExpect(jsonPath("$.productInfo.categoryCode", is("CPU")))
                .andExpect(jsonPath("$.productInfo.stockQuantity", is(20)))
                .andExpect(jsonPath("$.productInfo.status", is("ACTIVE")))
                .andExpect(jsonPath("$.specs.socket", is("LGA1700")))
                .andExpect(jsonPath("$.reviews", hasSize(0)));
    }

    @Test
    @DisplayName("Lỗi: GET /api/v1/products/{id} không tồn tại trả về 404 RESOURCE_NOT_FOUND")
    void given_missingProductId_whenGetDetail_thenReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/products/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode", is("RESOURCE_NOT_FOUND")));
    }

    @Test
    @DisplayName("Happy: Lọc theo ramType từ JSONB specs (không phân biệt hoa thường)")
    void given_ramType_whenGetProducts_thenFiltersCorrectly() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("category", "RAM")
                        .param("ramType", "ddr5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", greaterThan(0)))
                .andExpect(jsonPath("$.products[*].categoryCode", everyItem(is("RAM"))))
                .andExpect(jsonPath("$.products[*].specs.ramType", everyItem(is("DDR5"))));
    }

    @Test
    @DisplayName("Happy: Lọc theo formFactor từ JSONB specs")
    void given_formFactor_whenGetProducts_thenFiltersCorrectly() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("category", "MAINBOARD")
                        .param("formFactor", "Micro-ATX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", greaterThan(0)))
                .andExpect(jsonPath("$.products[*].categoryCode", everyItem(is("MAINBOARD"))))
                .andExpect(jsonPath("$.products[*].specs.formFactor", everyItem(is("Micro-ATX"))));
    }

    @Test
    @DisplayName("Happy: Kết hợp socket + ramType + formFactor và kiểm tra phân trang")
    void given_combinedSpecFiltersAndPagination_whenGetProducts_thenReturnsMatchingPage() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("category", "MAINBOARD")
                        .param("socket", "LGA1700")
                        .param("ramType", "DDR4")
                        .param("formFactor", "Micro-ATX")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "id")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", greaterThan(1)))
                .andExpect(jsonPath("$.totalPages", greaterThan(1)))
                .andExpect(jsonPath("$.products", hasSize(1)))
                .andExpect(jsonPath("$.products[0].specs.socket", is("LGA1700")))
                .andExpect(jsonPath("$.products[0].specs.ramType", is("DDR4")))
                .andExpect(jsonPath("$.products[0].specs.formFactor", is("Micro-ATX")));

        mockMvc.perform(get("/api/v1/products")
                        .param("category", "MAINBOARD")
                        .param("socket", "LGA1700")
                        .param("ramType", "DDR4")
                        .param("formFactor", "Micro-ATX")
                        .param("page", "1")
                        .param("size", "1")
                        .param("sortBy", "id")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products", hasSize(1)))
                .andExpect(jsonPath("$.products[0].specs.socket", is("LGA1700")))
                .andExpect(jsonPath("$.products[0].specs.ramType", is("DDR4")))
                .andExpect(jsonPath("$.products[0].specs.formFactor", is("Micro-ATX")));
    }

    @Test
    @DisplayName("Lỗi: GET /api/v1/products/0 trả về 400 VALIDATION_ERROR")
    void given_nonPositiveProductId_whenGetDetail_thenReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/products/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode", is("VALIDATION_ERROR")));
    }
}
