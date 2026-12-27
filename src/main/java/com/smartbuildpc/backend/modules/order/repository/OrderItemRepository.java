package com.smartbuildpc.backend.modules.order.repository;

import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    interface OrderItemCountProjection {
        Long getOrderId();
        Long getItemCount();
    }

    @Query("""
            SELECT oi.order.id AS orderId, COUNT(oi.id) AS itemCount
            FROM OrderItem oi
            WHERE oi.order.id IN :orderIds
            GROUP BY oi.order.id
            """)
    List<OrderItemCountProjection> countItemsByOrderIds(@Param("orderIds") Collection<Long> orderIds);

    boolean existsByProductId(Long productId);

    boolean existsByOrderIdAndProductId(Long orderId, Long productId);
}
