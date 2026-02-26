package com.laserorder.backend.repository;

import com.laserorder.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query(value = "SELECT TO_CHAR(created_at, 'Mon') as month, COUNT(id) as users " +
                   "FROM users " +
                   "GROUP BY TO_CHAR(created_at, 'Mon'), EXTRACT(MONTH FROM created_at), EXTRACT(YEAR FROM created_at) " +
                   "ORDER BY EXTRACT(YEAR FROM created_at), EXTRACT(MONTH FROM created_at)", nativeQuery = true)
    List<Object[]> getUserGrowthByMonth();
}
