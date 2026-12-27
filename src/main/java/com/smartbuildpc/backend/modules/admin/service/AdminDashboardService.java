package com.smartbuildpc.backend.modules.admin.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.admin.dto.AdminRevenueDashboardResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminRevenueDashboardResponse.RevenueTimelinePoint;
import com.smartbuildpc.backend.modules.admin.dto.AdminRevenueDashboardResponse.TopSellingProductDto;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.staff.service.StaffInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private static final int DEFAULT_RANGE_DAYS = 29;
    private static final int TOP_PRODUCTS_LIMIT = 5;

    private final JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public AdminRevenueDashboardResponse getRevenueDashboard(
            LocalDate from,
            LocalDate to,
            String groupBy
    ) {
        LocalDate effectiveTo = (to != null) ? to : LocalDate.now(ZoneOffset.UTC);
        LocalDate effectiveFrom = (from != null) ? from : effectiveTo.minusDays(DEFAULT_RANGE_DAYS);

        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Ngày bắt đầu (from) không được lớn hơn ngày kết thúc (to)"
            );
        }

        String normalizedGroupBy = normalizeGroupBy(groupBy);
        Instant startInstant = effectiveFrom.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endExclusiveInstant = effectiveTo.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Timestamp startTs = Timestamp.from(startInstant);
        Timestamp endTs = Timestamp.from(endExclusiveInstant);

        SummaryStats summary = querySummary(startTs, endTs);
        Map<String, Long> ordersByStatus = queryOrdersByStatus(startTs, endTs);
        Map<String, BigDecimal> revenueByMethod = queryRevenueByPaymentMethod(startTs, endTs);
        List<RevenueTimelinePoint> timeline = queryTimeline(startTs, endTs, normalizedGroupBy);
        List<TopSellingProductDto> topProducts = queryTopProducts(startTs, endTs);

        BigDecimal avgOrderValue = summary.recognizedOrderCount() > 0
                ? summary.totalRevenue().divide(BigDecimal.valueOf(summary.recognizedOrderCount()), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        long lowStockCount = productRepository.countLowStockByStatuses(
                List.of(ProductStatus.ACTIVE, ProductStatus.OUT_OF_STOCK),
                StaffInventoryService.DEFAULT_LOW_STOCK_THRESHOLD
        );
        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);
        long totalProducts = productRepository.countByStatusNot(ProductStatus.DISCONTINUED);

        return AdminRevenueDashboardResponse.builder()
                .from(effectiveFrom)
                .to(effectiveTo)
                .groupBy(normalizedGroupBy)
                .totalRevenue(summary.totalRevenue())
                .pendingRevenue(summary.pendingRevenue())
                .totalDiscount(summary.totalDiscount())
                .averageOrderValue(avgOrderValue)
                .totalOrders(summary.totalOrders())
                .completedOrders(summary.completedOrders())
                .cancelledOrders(summary.cancelledOrders())
                .lowStockCount(lowStockCount)
                .totalCustomers(totalCustomers)
                .totalProducts(totalProducts)
                .ordersByStatus(ordersByStatus)
                .revenueByPaymentMethod(revenueByMethod)
                .timeline(timeline)
                .topProducts(topProducts)
                .build();
    }

    private SummaryStats querySummary(Timestamp startTs, Timestamp endTs) {
        return jdbcTemplate.queryForObject(
                """
                SELECT
                    COALESCE(SUM(CASE WHEN status <> 'CANCELLED' AND (status = 'DELIVERED' OR payment_status = 'PAID') THEN final_price ELSE 0 END), 0) AS total_revenue,
                    COALESCE(SUM(CASE WHEN status IN ('PENDING', 'ASSEMBLING', 'SHIPPING') AND payment_status <> 'PAID' THEN final_price ELSE 0 END), 0) AS pending_revenue,
                    COALESCE(SUM(CASE WHEN status <> 'CANCELLED' AND (status = 'DELIVERED' OR payment_status = 'PAID') THEN discount_amount ELSE 0 END), 0) AS total_discount,
                    COUNT(*) AS total_orders,
                    COUNT(*) FILTER (WHERE status = 'DELIVERED') AS completed_orders,
                    COUNT(*) FILTER (WHERE status = 'CANCELLED') AS cancelled_orders,
                    COUNT(*) FILTER (WHERE status <> 'CANCELLED' AND (status = 'DELIVERED' OR payment_status = 'PAID')) AS recognized_count
                FROM orders
                WHERE created_at >= ? AND created_at < ?
                """,
                (rs, rowNum) -> new SummaryStats(
                        rs.getBigDecimal("total_revenue").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("pending_revenue").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("total_discount").setScale(2, RoundingMode.HALF_UP),
                        rs.getLong("total_orders"),
                        rs.getLong("completed_orders"),
                        rs.getLong("cancelled_orders"),
                        rs.getLong("recognized_count")
                ),
                startTs,
                endTs
        );
    }

    private Map<String, Long> queryOrdersByStatus(Timestamp startTs, Timestamp endTs) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            result.put(status.name(), 0L);
        }
        jdbcTemplate.query(
                """
                SELECT status, COUNT(*) AS cnt
                FROM orders
                WHERE created_at >= ? AND created_at < ?
                GROUP BY status
                """,
                rs -> {
                    result.put(rs.getString("status"), rs.getLong("cnt"));
                },
                startTs,
                endTs
        );
        return result;
    }

    private Map<String, BigDecimal> queryRevenueByPaymentMethod(Timestamp startTs, Timestamp endTs) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        jdbcTemplate.query(
                """
                SELECT payment_method, COALESCE(SUM(final_price), 0) AS revenue
                FROM orders
                WHERE created_at >= ? AND created_at < ?
                  AND status <> 'CANCELLED'
                  AND (status = 'DELIVERED' OR payment_status = 'PAID')
                GROUP BY payment_method
                ORDER BY revenue DESC
                """,
                rs -> {
                    result.put(
                            rs.getString("payment_method"),
                            rs.getBigDecimal("revenue").setScale(2, RoundingMode.HALF_UP)
                    );
                },
                startTs,
                endTs
        );
        return result;
    }

    private List<RevenueTimelinePoint> queryTimeline(Timestamp startTs, Timestamp endTs, String groupBy) {
        String dateFormat = "MONTH".equals(groupBy) ? "YYYY-MM" : "YYYY-MM-DD";
        String sql = "SELECT to_char(created_at AT TIME ZONE 'UTC', '" + dateFormat + "') AS period, "
                + "COUNT(*) AS order_count, "
                + "COALESCE(SUM(CASE WHEN status <> 'CANCELLED' AND (status = 'DELIVERED' OR payment_status = 'PAID') THEN final_price ELSE 0 END), 0) AS revenue "
                + "FROM orders "
                + "WHERE created_at >= ? AND created_at < ? "
                + "GROUP BY period "
                + "ORDER BY period ASC";

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> RevenueTimelinePoint.builder()
                        .period(rs.getString("period"))
                        .orderCount(rs.getLong("order_count"))
                        .revenue(rs.getBigDecimal("revenue").setScale(2, RoundingMode.HALF_UP))
                        .build(),
                startTs,
                endTs
        );
    }

    private List<TopSellingProductDto> queryTopProducts(Timestamp startTs, Timestamp endTs) {
        return jdbcTemplate.query(
                """
                SELECT
                    oi.product_id,
                    p.name AS product_name,
                    c.name AS category_name,
                    COALESCE(SUM(oi.quantity), 0) AS total_qty,
                    COALESCE(SUM(oi.subtotal), 0) AS total_revenue
                FROM order_items oi
                JOIN orders o ON o.id = oi.order_id
                JOIN products p ON p.id = oi.product_id
                JOIN categories c ON c.id = p.category_id
                WHERE o.created_at >= ? AND o.created_at < ?
                  AND o.status <> 'CANCELLED'
                  AND (o.status = 'DELIVERED' OR o.payment_status = 'PAID')
                GROUP BY oi.product_id, p.name, c.name
                ORDER BY total_revenue DESC, total_qty DESC
                LIMIT ?
                """,
                (rs, rowNum) -> TopSellingProductDto.builder()
                        .productId(rs.getLong("product_id"))
                        .productName(rs.getString("product_name"))
                        .categoryName(rs.getString("category_name"))
                        .totalQuantitySold(rs.getLong("total_qty"))
                        .totalRevenue(rs.getBigDecimal("total_revenue").setScale(2, RoundingMode.HALF_UP))
                        .build(),
                startTs,
                endTs,
                TOP_PRODUCTS_LIMIT
        );
    }

    private String normalizeGroupBy(String groupBy) {
        if (groupBy == null || groupBy.isBlank()) {
            return "DAY";
        }
        String normalized = groupBy.trim().toUpperCase(Locale.ROOT);
        if (!"DAY".equals(normalized) && !"MONTH".equals(normalized)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Tham số groupBy chỉ chấp nhận DAY hoặc MONTH"
            );
        }
        return normalized;
    }

    private record SummaryStats(
            BigDecimal totalRevenue,
            BigDecimal pendingRevenue,
            BigDecimal totalDiscount,
            long totalOrders,
            long completedOrders,
            long cancelledOrders,
            long recognizedOrderCount
    ) {
    }
}
