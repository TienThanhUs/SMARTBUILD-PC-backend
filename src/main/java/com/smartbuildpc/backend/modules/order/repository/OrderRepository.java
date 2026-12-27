package com.smartbuildpc.backend.modules.order.repository;

import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Page<Order> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(Long userId, OrderStatus status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"user", "coupon"})
    Page<Order> findAll(Specification<Order> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "coupon", "orderItems", "orderItems.product"})
    Optional<Order> findDetailById(Long id);

    @EntityGraph(attributePaths = {"user", "coupon", "orderItems", "orderItems.product"})
    Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    @Query("""
            SELECT DISTINCT o.id
            FROM Order o
            JOIN o.orderItems oi
            WHERE o.user.id = :userId
              AND o.status = com.smartbuildpc.backend.modules.order.entity.OrderStatus.DELIVERED
              AND oi.product.id = :productId
            ORDER BY o.id DESC
            """)
    List<Long> findDeliveredOrderIdsByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);
}
