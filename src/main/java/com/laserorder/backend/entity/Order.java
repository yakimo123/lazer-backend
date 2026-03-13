package com.laserorder.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "orders") // "ORDER" is reserved
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id") // Nullable for guest users
    private User user;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "customer_phone")
    private String customerPhone;

    @Column(name = "shipping_address")
    private String shippingAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id")
    private Material material;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "laser_machine_id")
    private LaserMachine laserMachine;

    @Column(name = "size")
    private String size;

    @OneToMany
    @JoinTable(
        name = "order_images",
        joinColumns = @JoinColumn(name = "order_id"),
        inverseJoinColumns = @JoinColumn(name = "image_id")
    )
    @BatchSize(size = 30)  // gom N queries thành 1 IN query: WHERE order_id IN (...)
    @Builder.Default
    private Set<Image> images = new HashSet<>();

    @Column(nullable = false)
    private String status;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "gcode_url")
    private String gcodeUrl;

    @Column(name = "svg_url")
    private String svgUrl;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Thông số khắc laser được áp dụng cho đơn hàng này  */
    @OneToOne(mappedBy = "order", fetch = FetchType.LAZY)
    private EngravingParameter engravingParameter;
}
