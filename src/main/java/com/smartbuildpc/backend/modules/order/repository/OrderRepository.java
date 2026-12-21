package com.smartbuildpc.backend.modules.order.repository;

import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(Long userId, OrderStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "coupon", "orderItems", "orderItems.product"})
    Optional<Order> findDetailById(Long id);

    @EntityGraph(attributePaths = {"user", "coupon", "orderItems", "orderItems.product"})
    Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);
}
