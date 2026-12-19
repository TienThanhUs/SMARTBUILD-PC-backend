package com.smartbuildpc.backend.modules.catalog.repository;

import com.smartbuildpc.backend.modules.catalog.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    interface ProductRatingProjection {
        Long getProductId();
        Double getAvgRating();
        Long getReviewCount();
    }

    @Query("""
            SELECT r.product.id AS productId,
                   AVG(CAST(r.rating AS double)) AS avgRating,
                   COUNT(r.id) AS reviewCount
            FROM Review r
            WHERE r.product.id IN :productIds
            GROUP BY r.product.id
            """)
    List<ProductRatingProjection> findRatingStatsByProductIds(@Param("productIds") Collection<Long> productIds);

    @EntityGraph(attributePaths = "user")
    Page<Review> findByProductIdOrderByCreatedAtDescIdDesc(Long productId, Pageable pageable);
}
