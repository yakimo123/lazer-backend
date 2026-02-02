package com.laserorder.backend.repository;

import com.laserorder.backend.entity.Transaction;
import com.laserorder.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByUserOrderByCreatedAtDesc(User user);
    List<Transaction> findByUserIdOrderByCreatedAtDesc(Long userId);
}
