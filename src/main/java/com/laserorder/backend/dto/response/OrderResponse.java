package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @Builder
public class OrderResponse {
    private Long id;
    private UserResponse user;
    private String guestName;
    private String guestPhone;
    private String shippingAddress;
    private String size;
    /** Path/URL of the single image being engraved */
    private String imagePath;
    private String status;
    private BigDecimal totalAmount;
    private String rejectionReason;
    private String gcodeUrl;
    private String svgUrl;
    private LocalDateTime createdAt;
    private EngravingParameterResponse engravingParameter;
}
