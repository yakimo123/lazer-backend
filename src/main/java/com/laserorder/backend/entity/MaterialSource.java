package com.laserorder.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "material_source")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class MaterialSource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;
}
