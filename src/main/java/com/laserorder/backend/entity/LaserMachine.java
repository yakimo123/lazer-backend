package com.laserorder.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "laser_machine")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class LaserMachine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String status; // e.g., AVAILABLE, BUSY
}
