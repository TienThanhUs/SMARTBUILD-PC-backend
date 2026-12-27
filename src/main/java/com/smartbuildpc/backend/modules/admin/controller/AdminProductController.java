package com.smartbuildpc.backend.modules.admin.controller;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductDeleteResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductResponse;
import com.smartbuildpc.backend.modules.admin.service.AdminProductService;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin - Products", description = "API quản lý sản phẩm linh kiện dành cho Admin")
public class AdminProductController {

    private final AdminProductService adminProductService;

    @GetMapping
    @Operation(summary = "Lấy danh sách sản phẩm (gồm cả hết hàng, ẩn, ngừng kinh doanh)")
    public ResponseEntity<PageResponse<AdminProductResponse>> getProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(
                adminProductService.getProducts(categoryId, status, keyword, page, size, sortBy, sortDir)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết sản phẩm")
    public ResponseEntity<AdminProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(adminProductService.getProductById(id));
    }

    @PostMapping
    @Operation(summary = "Thêm sản phẩm mới")
    public ResponseEntity<AdminProductResponse> createProduct(
            @Valid @RequestBody AdminProductRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminProductService.createProduct(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin sản phẩm")
    public ResponseEntity<AdminProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody AdminProductRequest request
    ) {
        return ResponseEntity.ok(adminProductService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa sản phẩm (chuyển DISCONTINUED nếu đã phát sinh đơn/giỏ/đánh giá)")
    public ResponseEntity<AdminProductDeleteResponse> deleteProduct(@PathVariable Long id) {
        return ResponseEntity.ok(adminProductService.deleteProduct(id));
    }
}
