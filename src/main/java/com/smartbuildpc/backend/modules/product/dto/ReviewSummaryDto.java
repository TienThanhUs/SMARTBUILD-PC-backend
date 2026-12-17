package com.smartbuildpc.backend.modules.product.dto;

import com.smartbuildpc.backend.modules.review.entity.Review;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewSummaryDto {

    private Long id;
    private Long userId;
    private String userFullName;
    private Integer rating;
    private String comment;
    private Instant createdAt;

    public static ReviewSummaryDto from(Review review) {
        return ReviewSummaryDto.builder()
                .id(review.getId())
                .userId(review.getUser().getId())
                .userFullName(review.getUser().getFullName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
