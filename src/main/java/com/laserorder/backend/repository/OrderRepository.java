package com.laserorder.backend.repository;

import com.laserorder.backend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserId(Long userId);
    List<Order> findByCustomerPhone(String customerPhone);
    java.util.Optional<Order> findFirstByLaserMachineIdAndStatusOrderByCreatedAtAsc(Long laserMachineId, String status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status = 'DONE'")
    BigDecimal calculateTotalRevenue();

    // Group by month and year using Postgres TO_CHAR function
    @Query(value = "SELECT TO_CHAR(created_at, 'Mon') as month, SUM(total_amount) as revenue, COUNT(id) as orders " +
                   "FROM orders " +
                   "WHERE status = 'DONE' " +
                   "GROUP BY TO_CHAR(created_at, 'Mon'), EXTRACT(MONTH FROM created_at), EXTRACT(YEAR FROM created_at) " +
                   "ORDER BY EXTRACT(YEAR FROM created_at), EXTRACT(MONTH FROM created_at)", nativeQuery = true)
    List<Object[]> getRevenueByMonth();

    @Query(value = "SELECT status, COUNT(id) as count " +
                   "FROM orders " +
                   "GROUP BY status", nativeQuery = true)
    List<Object[]> getOrdersByStatus();

    // Group by material name to find top products
    @Query(value = "SELECT m.name as name, COUNT(o.id) as orders, SUM(o.total_amount) as revenue " +
                   "FROM orders o " +
                   "JOIN material m ON o.material_id = m.id " +
                   "WHERE o.status = 'DONE' " +
                   "GROUP BY m.id, m.name " +
                   "ORDER BY orders DESC " +
                   "LIMIT :limit", nativeQuery = true)
    List<Object[]> getTopProductsLimit(@Param("limit") int limit);
}
