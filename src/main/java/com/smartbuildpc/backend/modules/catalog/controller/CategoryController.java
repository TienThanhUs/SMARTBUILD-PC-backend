package com.smartbuildpc.backend.modules.catalog.controller;

import com.smartbuildpc.backend.modules.catalog.dto.CategoryResponse;
import com.smartbuildpc.backend.modules.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Catalog - Categories", description = "API danh mục linh kiện")
public class CategoryController {

    private final CatalogService catalogService;

    @GetMapping
    @Operation(summary = "Lấy danh sách danh mục linh kiện")
    public ResponseEntity<List<CategoryResponse>> getCategories() {
        return ResponseEntity.ok(catalogService.getAllCategories());
    }
}
