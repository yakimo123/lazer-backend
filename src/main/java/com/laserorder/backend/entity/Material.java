package com.laserorder.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "material")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Material {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column
    private String color;

    @Column(name = "image_url")
    private String imageUrl;

    /** Optional description: e.g. "Wood - 3mm", "Acrylic - Transparent" */
    @Column
    private String description;

    @Column(name = "price_per_unit", nullable = false)
    private BigDecimal pricePerUnit;

    // ── Engraving Parameter Template (mẫu thông số khắc mặc định) ──────────────
    /** Công suất laser (%), ví dụ: 80 */
    @Column(name = "default_power")
    private Integer defaultPower;

    /** Tốc độ khắc (mm/min), ví dụ: 3000 */
    @Column(name = "default_speed")
    private Integer defaultSpeed;

    /** Độ phân giải (DPI), ví dụ: 254 */
    @Column(name = "default_dpi")
    private Integer defaultDpi;

    /** Số lần chạy lại, ví dụ: 2 */
    @Column(name = "default_passes")
    private Integer defaultPasses;

    /** Chế độ khắc: RASTER hoặc VECTOR */
    @Column(name = "default_mode")
    private String defaultMode;
}
