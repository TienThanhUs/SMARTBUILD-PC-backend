package com.smartbuildpc.backend.modules.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminRevenueDashboardResponse {

    private LocalDate from;
    private LocalDate to;
    private String groupBy;
    private BigDecimal totalRevenue;
    private BigDecimal pendingRevenue;
    private BigDecimal totalDiscount;
    private BigDecimal averageOrderValue;
    private long totalOrders;
    private long completedOrders;
    private long cancelledOrders;
    private long lowStockCount;
    private long totalCustomers;
    private long totalProducts;
    private Map<String, Long> ordersByStatus;
    private Map<String, BigDecimal> revenueByPaymentMethod;
    private List<RevenueTimelinePoint> timeline;
    private List<TopSellingProductDto> topProducts;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevenueTimelinePoint {
        private String period;
        private long orderCount;
        private BigDecimal revenue;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopSellingProductDto {
        private Long productId;
        private String productName;
        private String categoryName;
        private long totalQuantitySold;
        private BigDecimal totalRevenue;
    }
}
