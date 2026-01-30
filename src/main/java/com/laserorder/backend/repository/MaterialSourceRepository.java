package com.laserorder.backend.repository;

import com.laserorder.backend.entity.MaterialSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MaterialSourceRepository extends JpaRepository<MaterialSource, Long> {
}
