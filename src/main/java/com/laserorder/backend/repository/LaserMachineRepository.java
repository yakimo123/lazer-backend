package com.laserorder.backend.repository;

import com.laserorder.backend.entity.LaserMachine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LaserMachineRepository extends JpaRepository<LaserMachine, Long> {
}
