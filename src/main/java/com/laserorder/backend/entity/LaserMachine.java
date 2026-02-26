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

    @Column(nullable = false, unique = true)
    private String name;

    @Column(unique = true)
    private String macAddress;

    /** e.g. "CO2 60W – Dùng cho gỗ, acrylic" */
    @Column
    private String description;

    /**
     * Machine status: AVAILABLE, BUSY, OFFLINE, MAINTENANCE
     * Automatically managed by order processing lifecycle and heartbeats.
     */
    @Column(nullable = false)
    @Builder.Default
    private String status = "AVAILABLE";

    @Column(name = "last_seen_at")
    private java.time.LocalDateTime lastSeenAt;
}
