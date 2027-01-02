package com.smartbuildpc.backend.modules.review.controller;

import com.smartbuildpc.backend.modules.review.dto.CreateReviewRequest;
import com.smartbuildpc.backend.modules.review.dto.ProductReviewListResponse;
import com.smartbuildpc.backend.modules.review.dto.ReviewResponse;
import com.smartbuildpc.backend.modules.review.dto.UpdateReviewRequest;
import com.smartbuildpc.backend.modules.review.service.ReviewService;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
@RequestMapping("/api/v1/products/{productId}/reviews")
@RequiredArgsConstructor
@Tag(name = "Product Reviews", description = "API xem và quản lý đánh giá sản phẩm")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    @Operation(summary = "Lấy danh sách đánh giá của sản phẩm (lọc theo rating, sắp xếp, kèm điểm trung bình)")
    public ResponseEntity<ProductReviewListResponse> getProductReviews(
            @PathVariable Long productId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(reviewService.getProductReviews(productId, rating, page, size, sortBy, sortDir));
    }

    @PostMapping
    @Operation(
            summary = "Gửi đánh giá sản phẩm (chỉ cho đơn hàng đã giao DELIVERED)",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<ReviewResponse> createReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long productId,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        ReviewResponse created = reviewService.createReview(principal.getId(), productId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{reviewId}")
    @Operation(
            summary = "Chỉnh sửa đánh giá của chính mình",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<ReviewResponse> updateReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long productId,
            @PathVariable Long reviewId,
            @Valid @RequestBody UpdateReviewRequest request
    ) {
        return ResponseEntity.ok(reviewService.updateReview(principal.getId(), productId, reviewId, request));
    }

    @DeleteMapping("/{reviewId}")
    @Operation(
            summary = "Xóa đánh giá (chủ sở hữu hoặc Admin)",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<Void> deleteReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long productId,
            @PathVariable Long reviewId
    ) {
        reviewService.deleteReview(principal.getId(), principal.getRole(), productId, reviewId);
        return ResponseEntity.noContent().build();
    }
}
