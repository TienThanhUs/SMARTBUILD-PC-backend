package com.smartbuildpc.backend.modules.review.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.review.dto.CreateReviewRequest;
import com.smartbuildpc.backend.modules.review.dto.ProductReviewListResponse;
import com.smartbuildpc.backend.modules.review.dto.ReviewResponse;
import com.smartbuildpc.backend.modules.review.dto.UpdateReviewRequest;
import com.smartbuildpc.backend.modules.review.entity.Review;
import com.smartbuildpc.backend.modules.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "createdAt", "rating");

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public ProductReviewListResponse getProductReviews(
            Long productId,
            Integer rating,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (!productRepository.existsById(productId)) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND,
                    "Không tìm thấy sản phẩm với id: " + productId
            );
        }
        if (rating != null && (rating < 1 || rating > 5)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Bộ lọc số sao (rating) phải nằm trong khoảng 1 đến 5"
            );
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String resolvedSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = "id".equals(resolvedSort)
                ? Sort.by(direction, "id")
                : Sort.by(new Sort.Order(direction, resolvedSort), new Sort.Order(Sort.Direction.DESC, "id"));
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Page<Review> reviewPage = (rating != null)
                ? reviewRepository.findByProductIdAndRating(productId, rating, pageable)
                : reviewRepository.findByProductId(productId, pageable);
        Double rawAvg = reviewRepository.findAverageRatingByProductId(productId);
        double averageRating = rawAvg == null
                ? 0.0
                : BigDecimal.valueOf(rawAvg).setScale(1, RoundingMode.HALF_UP).doubleValue();
        long totalReviews = reviewRepository.countByProductId(productId);

        return ProductReviewListResponse.builder()
                .productId(productId)
                .averageRating(averageRating)
                .totalReviews(totalReviews)
                .content(reviewPage.getContent().stream().map(ReviewResponse::from).toList())
                .page(reviewPage.getNumber())
                .size(reviewPage.getSize())
                .totalElements(reviewPage.getTotalElements())
                .totalPages(reviewPage.getTotalPages())
                .first(reviewPage.isFirst())
                .last(reviewPage.isLast())
                .build();
    }

    @Transactional
    public ReviewResponse createReview(Long userId, Long productId, CreateReviewRequest request) {
        if (!productRepository.existsById(productId)) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND,
                    "Không tìm thấy sản phẩm với id: " + productId
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với id: " + userId
                ));

        Long resolvedOrderId = resolveEligibleOrderId(userId, productId, request.getOrderId());

        if (reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, resolvedOrderId)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Bạn đã đánh giá sản phẩm này cho đơn hàng #" + resolvedOrderId + " rồi"
            );
        }

        String sanitizedComment = normalizeComment(request.getComment());
        Review review = Review.builder()
                .productId(productId)
                .user(user)
                .orderId(resolvedOrderId)
                .rating(request.getRating())
                .comment(sanitizedComment)
                .createdAt(Instant.now())
                .build();

        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional
    public ReviewResponse updateReview(Long userId, Long productId, Long reviewId, UpdateReviewRequest request) {
        Review review = reviewRepository.findWithUserByIdAndProductId(reviewId, productId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy đánh giá với id: " + reviewId
                ));

        if (!review.getUser().getId().equals(userId)) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN,
                    "Bạn chỉ có thể chỉnh sửa đánh giá của chính mình"
            );
        }

        review.setRating(request.getRating());
        review.setComment(normalizeComment(request.getComment()));

        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional
    public void deleteReview(Long userId, Role role, Long productId, Long reviewId) {
        Review review = reviewRepository.findWithUserByIdAndProductId(reviewId, productId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy đánh giá với id: " + reviewId
                ));

        boolean isOwner = review.getUser().getId().equals(userId);
        boolean isAdmin = role == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN,
                    "Bạn không có quyền xóa đánh giá này"
            );
        }

        reviewRepository.delete(review);
    }

    private Long resolveEligibleOrderId(Long userId, Long productId, Long requestedOrderId) {
        if (requestedOrderId != null) {
            Order order = orderRepository.findById(requestedOrderId)
                    .orElseThrow(() -> new BusinessException(
                            ErrorCode.RESOURCE_NOT_FOUND,
                            "Không tìm thấy đơn hàng với id: " + requestedOrderId
                    ));

            if (!order.getUser().getId().equals(userId)) {
                throw new BusinessException(
                        ErrorCode.FORBIDDEN,
                        "Bạn không có quyền đánh giá theo đơn hàng của người dùng khác"
                );
            }

            if (order.getStatus() != OrderStatus.DELIVERED) {
                throw new BusinessException(
                        ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Chỉ có thể đánh giá sản phẩm sau khi đơn hàng đã giao thành công (DELIVERED)"
                );
            }

            if (!orderItemRepository.existsByOrderIdAndProductId(requestedOrderId, productId)) {
                throw new BusinessException(
                        ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Đơn hàng #" + requestedOrderId + " không chứa sản phẩm này"
                );
            }

            return requestedOrderId;
        }

        List<Long> deliveredOrderIds = orderRepository.findDeliveredOrderIdsByUserAndProduct(userId, productId);
        if (deliveredOrderIds.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Bạn cần mua và nhận sản phẩm thành công (đơn DELIVERED) trước khi đánh giá"
            );
        }

        Set<Long> reviewedOrderIds = new HashSet<>(
                reviewRepository.findReviewedOrderIdsByUserAndProduct(userId, productId)
        );
        return deliveredOrderIds.stream()
                .filter(id -> !reviewedOrderIds.contains(id))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.CONFLICT_STATE,
                        "Bạn đã đánh giá sản phẩm này cho tất cả các đơn hàng đã giao"
                ));
    }

    private String normalizeComment(String comment) {
        if (comment == null) {
            return null;
        }
        String trimmed = comment.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
