package com.smartbuildpc.backend.modules.payment.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PaymentOrderJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public record OrderPaymentSnapshot(
            Long id,
            Long userId,
            Long couponId,
            BigDecimal finalPrice,
            String paymentMethod,
            String paymentStatus,
            String status
    ) {
    }

    public record OrderItemStockRow(Long productId, int quantity) {
    }

    public Optional<OrderPaymentSnapshot> findOrderById(Long orderId) {
        List<OrderPaymentSnapshot> rows = jdbcTemplate.query(
                "SELECT id, user_id, coupon_id, final_price, payment_method, payment_status, status FROM orders WHERE id = ?",
                (rs, rowNum) -> new OrderPaymentSnapshot(
                        rs.getLong("id"),
                        rs.getLong("user_id"),
                        rs.getObject("coupon_id") != null ? rs.getLong("coupon_id") : null,
                        rs.getBigDecimal("final_price"),
                        rs.getString("payment_method"),
                        rs.getString("payment_status"),
                        rs.getString("status")
                ),
                orderId
        );
        return rows.stream().findFirst();
    }

    public void updateOrderPaymentStatus(Long orderId, String paymentStatus) {
        jdbcTemplate.update(
                "UPDATE orders SET payment_status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                paymentStatus,
                orderId
        );
    }

    public List<OrderPaymentSnapshot> findExpiredPendingVnPayOrders(Instant cutoff) {
        return jdbcTemplate.query(
                """
                SELECT id, user_id, coupon_id, final_price, payment_method, payment_status, status
                FROM orders
                WHERE payment_method = 'VNPAY'
                  AND payment_status = 'UNPAID'
                  AND status = 'PENDING'
                  AND created_at < ?
                FOR UPDATE SKIP LOCKED
                """,
                (rs, rowNum) -> new OrderPaymentSnapshot(
                        rs.getLong("id"),
                        rs.getLong("user_id"),
                        rs.getObject("coupon_id") != null ? rs.getLong("coupon_id") : null,
                        rs.getBigDecimal("final_price"),
                        rs.getString("payment_method"),
                        rs.getString("payment_status"),
                        rs.getString("status")
                ),
                Timestamp.from(cutoff)
        );
    }

    public int cancelOrderIfStillPending(Long orderId) {
        return jdbcTemplate.update(
                """
                UPDATE orders
                SET status = 'CANCELLED', payment_status = 'FAILED', updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'PENDING' AND payment_status = 'UNPAID'
                """,
                orderId
        );
    }

    public List<OrderItemStockRow> findOrderItems(Long orderId) {
        return jdbcTemplate.query(
                "SELECT product_id, quantity FROM order_items WHERE order_id = ?",
                (rs, rowNum) -> new OrderItemStockRow(rs.getLong("product_id"), rs.getInt("quantity")),
                orderId
        );
    }

    public void restoreProductStock(Long productId, int quantity) {
        jdbcTemplate.update(
                """
                UPDATE products
                SET stock_quantity = stock_quantity + ?,
                    status = CASE WHEN status = 'OUT_OF_STOCK' AND (stock_quantity + ?) > 0 THEN 'ACTIVE' ELSE status END,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                quantity,
                quantity,
                productId
        );
    }

    public void decrementCouponUsedCount(Long couponId) {
        jdbcTemplate.update(
                "UPDATE coupons SET used_count = GREATEST(0, used_count - 1) WHERE id = ?",
                couponId
        );
    }
}
