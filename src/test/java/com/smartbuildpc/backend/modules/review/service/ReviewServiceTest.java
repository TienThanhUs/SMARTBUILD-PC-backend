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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReviewService reviewService;

    @Test
    @DisplayName("Lấy danh sách đánh giá trả về điểm trung bình làm tròn 1 chữ số và tổng số đánh giá")
    void getProductReviews_returnsAverageAndPagination() {
        User user = User.builder().id(10L).fullName("Nguyễn Văn A").build();
        Review review = Review.builder()
                .id(1L).productId(5L).orderId(20L).user(user).rating(5).comment("Rất tốt").createdAt(Instant.now())
                .build();

        given(productRepository.existsById(5L)).willReturn(true);
        given(reviewRepository.findByProductId(any(Long.class), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(review)));
        given(reviewRepository.findAverageRatingByProductId(5L)).willReturn(4.6666);
        given(reviewRepository.countByProductId(5L)).willReturn(3L);

        ProductReviewListResponse res = reviewService.getProductReviews(5L, null, 0, 10, "createdAt", "desc");

        assertThat(res.getProductId()).isEqualTo(5L);
        assertThat(res.getAverageRating()).isEqualTo(4.7);
        assertThat(res.getTotalReviews()).isEqualTo(3L);
        assertThat(res.getContent()).hasSize(1);
        assertThat(res.getContent().getFirst().getUserFullName()).isEqualTo("Nguyễn Văn A");
    }

    @Test
    @DisplayName("Tạo đánh giá tự động chọn đơn hàng DELIVERED chưa được đánh giá")
    void createReview_withoutOrderId_picksUnreviewedDeliveredOrder() {
        User user = User.builder().id(1L).fullName("Thiên").build();
        CreateReviewRequest req = CreateReviewRequest.builder().rating(5).comment("  Chạy êm  ").build();

        given(productRepository.existsById(2L)).willReturn(true);
        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(orderRepository.findDeliveredOrderIdsByUserAndProduct(1L, 2L)).willReturn(List.of(100L, 99L));
        given(reviewRepository.findReviewedOrderIdsByUserAndProduct(1L, 2L)).willReturn(List.of(100L));
        given(reviewRepository.existsByUserIdAndProductIdAndOrderId(1L, 2L, 99L)).willReturn(false);
        given(reviewRepository.save(any(Review.class))).willAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(55L);
            return r;
        });

        ReviewResponse res = reviewService.createReview(1L, 2L, req);

        assertThat(res.getId()).isEqualTo(55L);
        assertThat(res.getOrderId()).isEqualTo(99L);
        assertThat(res.getRating()).isEqualTo(5);
        assertThat(res.getComment()).isEqualTo("Chạy êm");
    }

    @Test
    @DisplayName("Tạo đánh giá với đơn chưa DELIVERED bị từ chối")
    void createReview_nonDeliveredOrder_throwsBusinessRuleViolation() {
        User owner = User.builder().id(1L).fullName("Thiên").build();
        Order order = Order.builder().id(10L).user(owner).status(OrderStatus.ASSEMBLING).build();
        CreateReviewRequest req = CreateReviewRequest.builder().orderId(10L).rating(4).build();

        given(productRepository.existsById(2L)).willReturn(true);
        given(userRepository.findById(1L)).willReturn(Optional.of(owner));
        given(orderRepository.findById(10L)).willReturn(Optional.of(order));

        assertThatThrownBy(() -> reviewService.createReview(1L, 2L, req))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION);
    }

    @Test
    @DisplayName("Tạo đánh giá trùng cùng user + product + order bị CONFLICT_STATE")
    void createReview_duplicate_throwsConflict() {
        User owner = User.builder().id(1L).fullName("Thiên").build();
        Order order = Order.builder().id(10L).user(owner).status(OrderStatus.DELIVERED).build();
        CreateReviewRequest req = CreateReviewRequest.builder().orderId(10L).rating(5).build();

        given(productRepository.existsById(2L)).willReturn(true);
        given(userRepository.findById(1L)).willReturn(Optional.of(owner));
        given(orderRepository.findById(10L)).willReturn(Optional.of(order));
        given(orderItemRepository.existsByOrderIdAndProductId(10L, 2L)).willReturn(true);
        given(reviewRepository.existsByUserIdAndProductIdAndOrderId(1L, 2L, 10L)).willReturn(true);

        assertThatThrownBy(() -> reviewService.createReview(1L, 2L, req))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);
    }

    @Test
    @DisplayName("Chỉnh sửa đánh giá của người khác bị FORBIDDEN")
    void updateReview_notOwner_throwsForbidden() {
        User owner = User.builder().id(1L).build();
        Review review = Review.builder().id(9L).productId(2L).user(owner).rating(4).build();
        UpdateReviewRequest req = UpdateReviewRequest.builder().rating(1).comment("Hack").build();

        given(reviewRepository.findWithUserByIdAndProductId(9L, 2L)).willReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.updateReview(2L, 2L, 9L, req))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    @DisplayName("Admin có quyền xóa đánh giá của người dùng khác")
    void deleteReview_byAdmin_succeeds() {
        User owner = User.builder().id(1L).build();
        Review review = Review.builder().id(9L).productId(2L).user(owner).rating(2).build();

        given(reviewRepository.findWithUserByIdAndProductId(9L, 2L)).willReturn(Optional.of(review));

        reviewService.deleteReview(99L, Role.ADMIN, 2L, 9L);

        verify(reviewRepository).delete(review);
    }

    @Test
    @DisplayName("Lọc đánh giá với rating ngoài khoảng 1..5 bị VALIDATION_ERROR")
    void getProductReviews_invalidRatingFilter_throwsValidationError() {
        given(productRepository.existsById(5L)).willReturn(true);

        assertThatThrownBy(() -> reviewService.getProductReviews(5L, 6, 0, 10, "createdAt", "desc"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }
}
