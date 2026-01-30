package com.laserorder.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "engraving_parameter")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class EngravingParameter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    private int power;
    private int speed;
    private int dpi;
    private int passes;
    private String mode;
}
