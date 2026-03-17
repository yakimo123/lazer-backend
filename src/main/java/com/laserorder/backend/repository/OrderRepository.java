package com.laserorder.backend.repository;

import com.laserorder.backend.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // JOIN FETCH user + engravingParameter trong cùng 1 query → tránh N+1
    // KHÔNG JOIN images (collection) vì sẽ gây Hibernate pagination warning
    // images được xử lý bằng @BatchSize trên Order.images
    @Override
    @EntityGraph(attributePaths = {"user", "engravingParameter"})
    Page<Order> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"user", "engravingParameter"})
    Page<Order> findByStatus(String status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"user", "engravingParameter"})
    Optional<Order> findById(Long id);

    @EntityGraph(attributePaths = {"user", "engravingParameter"})
    List<Order> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "engravingParameter"})
    List<Order> findByCustomerPhone(String customerPhone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findFirstByLaserMachineIdAndStatusOrderByCreatedAtAsc(Long laserMachineId, String status);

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
