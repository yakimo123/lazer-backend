package com.laserorder.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "print_pricing")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class PrintPricing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @Column(nullable = false)
    private String size;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "laser_machine_id", nullable = false)
    private LaserMachine laserMachine;

    // Database schema uses "price", but we rename it in DTOs to basePrice
    @Column(name = "price", nullable = false)
    private BigDecimal basePrice;
}
