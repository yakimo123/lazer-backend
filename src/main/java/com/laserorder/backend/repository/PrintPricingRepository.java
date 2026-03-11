package com.laserorder.backend.repository;

import com.laserorder.backend.entity.PrintPricing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrintPricingRepository extends JpaRepository<PrintPricing, Long> {
    Optional<PrintPricing> findByMaterialIdAndSizeAndLaserMachineId(Long materialId, String size, Long laserMachineId);
    
    java.util.List<PrintPricing> findByMaterialIdAndLaserMachineId(Long materialId, Long laserMachineId);
    
    java.util.List<PrintPricing> findByMaterialId(Long materialId);
}
