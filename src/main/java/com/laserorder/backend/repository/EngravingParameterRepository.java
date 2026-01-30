package com.laserorder.backend.repository;

import com.laserorder.backend.entity.EngravingParameter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EngravingParameterRepository extends JpaRepository<EngravingParameter, Long> {
    Optional<EngravingParameter> findByOrderId(Long orderId);
}
