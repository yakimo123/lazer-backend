package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.response.DashboardStatsResponse;
import com.laserorder.backend.repository.OrderRepository;
import com.laserorder.backend.repository.UserRepository;
import com.laserorder.backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AdminServiceImpl implements AdminService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Override
    public DashboardStatsResponse getDashboardStats() {
        log.info("Fetching dashboard statistics");

        BigDecimal totalRevenue = orderRepository.calculateTotalRevenue();
        Long totalOrders = orderRepository.count();
        Long totalUsers = userRepository.count();

        // Calculate conversion rate: (totalOrders / totalUsers) * 100
        BigDecimal conversionRate = BigDecimal.ZERO;
        if (totalUsers != null && totalUsers > 0 && totalOrders != null) {
            conversionRate = BigDecimal.valueOf(totalOrders)
                    .divide(BigDecimal.valueOf(totalUsers), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // Process Revenue by Month
        List<Object[]> revenueRaw = orderRepository.getRevenueByMonth();
        List<DashboardStatsResponse.MonthlyRevenue> revenueByMonth = new ArrayList<>();
        for (Object[] row : revenueRaw) {
            String month = (String) row[0];
            BigDecimal revenue = (BigDecimal) row[1];
            Long orders = ((Number) row[2]).longValue();
            revenueByMonth.add(DashboardStatsResponse.MonthlyRevenue.builder()
                    .month(month != null ? month.trim() : "")
                    .revenue(revenue)
                    .orders(orders)
                    .build());
        }

        // Process User Growth
        List<Object[]> userGrowthRaw = userRepository.getUserGrowthByMonth();
        List<DashboardStatsResponse.MonthlyUserGrowth> userGrowth = new ArrayList<>();
        long cumulativeUsers = 0;
        for (Object[] row : userGrowthRaw) {
            String month = (String) row[0];
            Long monthlyUsers = ((Number) row[1]).longValue();
            cumulativeUsers += monthlyUsers; // Running total of users
            userGrowth.add(DashboardStatsResponse.MonthlyUserGrowth.builder()
                    .month(month != null ? month.trim() : "")
                    .users(cumulativeUsers)
                    .build());
        }

        // Process Orders by Status
        List<Object[]> statusRaw = orderRepository.getOrdersByStatus();
        List<DashboardStatsResponse.OrderStatusCount> ordersByStatus = new ArrayList<>();
        for (Object[] row : statusRaw) {
            String status = (String) row[0];
            Long count = ((Number) row[1]).longValue();
            ordersByStatus.add(DashboardStatsResponse.OrderStatusCount.builder()
                    .status(status)
                    .count(count)
                    .build());
        }

        // Process Top Products
        List<Object[]> topProductsRaw = orderRepository.getTopProductsLimit(5);
        List<DashboardStatsResponse.TopProduct> topProducts = new ArrayList<>();
        for (Object[] row : topProductsRaw) {
            String name = (String) row[0];
            Long orders = ((Number) row[1]).longValue();
            BigDecimal revenue = (BigDecimal) row[2];
            topProducts.add(DashboardStatsResponse.TopProduct.builder()
                    .name(name)
                    .orders(orders)
                    .revenue(revenue)
                    .build());
        }

        return DashboardStatsResponse.builder()
                .totalRevenue(totalRevenue)
                .totalOrders(totalOrders)
                .totalUsers(totalUsers)
                .conversionRate(conversionRate)
                .revenueByMonth(revenueByMonth)
                .userGrowth(userGrowth)
                .ordersByStatus(ordersByStatus)
                .topProducts(topProducts)
                .build();
    }
}
