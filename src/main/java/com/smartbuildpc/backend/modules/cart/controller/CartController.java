package com.smartbuildpc.backend.modules.cart.controller;

import com.smartbuildpc.backend.modules.cart.dto.AddCartItemRequest;
import com.smartbuildpc.backend.modules.cart.dto.BatchAddCartItemRequest;
import com.smartbuildpc.backend.modules.cart.dto.CartResponse;
import com.smartbuildpc.backend.modules.cart.dto.UpdateCartItemRequest;
import com.smartbuildpc.backend.modules.cart.service.CartServiceImpl;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Cart", description = "Quản lý giỏ hàng cá nhân & thêm trọn bộ linh kiện")
public class CartController {

    private final CartServiceImpl cartService;

    @GetMapping
    @Operation(summary = "Lấy giỏ hàng hiện tại của khách hàng")
    public ResponseEntity<CartResponse> getCart(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(cartService.getCart(principal.getId()));
    }

    @PostMapping("/items")
    @Operation(summary = "Thêm một sản phẩm vào giỏ hàng")
    public ResponseEntity<CartResponse> addItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AddCartItemRequest request
    ) {
        return ResponseEntity.ok(cartService.addItem(principal.getId(), request));
    }

    @PostMapping("/add-batch")
    @Operation(summary = "Thêm nhiều sản phẩm cùng lúc (dùng cho AI Smart PC Builder)")
    public ResponseEntity<CartResponse> addBatch(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BatchAddCartItemRequest request
    ) {
        return ResponseEntity.ok(cartService.addBatch(principal.getId(), request));
    }

    @PatchMapping("/items/{cartItemId}")
    @Operation(summary = "Cập nhật số lượng sản phẩm trong giỏ")
    public ResponseEntity<CartResponse> updateItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long cartItemId,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        return ResponseEntity.ok(cartService.updateItemQuantity(principal.getId(), cartItemId, request));
    }

    @DeleteMapping("/items/{cartItemId}")
    @Operation(summary = "Xóa sản phẩm khỏi giỏ hàng")
    public ResponseEntity<CartResponse> removeItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long cartItemId
    ) {
        return ResponseEntity.ok(cartService.removeItem(principal.getId(), cartItemId));
    }
}
