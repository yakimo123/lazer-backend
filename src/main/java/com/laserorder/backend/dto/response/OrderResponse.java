package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @Builder
public class OrderResponse {
    private Long id;
    private Long userId;
    private String customerName;
    private String customerPhone;
    private String materialName;
    private String laserMachineName;
    private String size;
    /** Path/URL of the single image being engraved */
    private String imagePath;
    private String status;
    private BigDecimal totalCost;
    private String gcodeUrl;
    private LocalDateTime createdAt;
}
