package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter @Setter @Builder
public class DashboardStatsResponse {
    private BigDecimal totalRevenue;
    private Long totalOrders;
    private Long totalUsers;
    private BigDecimal conversionRate;
    
    private List<MonthlyRevenue> revenueByMonth;
    private List<MonthlyUserGrowth> userGrowth;
    private List<OrderStatusCount> ordersByStatus;
    private List<TopProduct> topProducts;

    @Getter @Setter @Builder
    public static class MonthlyRevenue {
        private String month;
        private BigDecimal revenue;
        private Long orders;
    }

    @Getter @Setter @Builder
    public static class MonthlyUserGrowth {
        private String month;
        private Long users;
    }

    @Getter @Setter @Builder
    public static class OrderStatusCount {
        private String status;
        private Long count;
    }

    @Getter @Setter @Builder
    public static class TopProduct {
        private String name;
        private Long orders;
        private BigDecimal revenue;
    }
}
