package com.laserorder.backend.dto.response;

import com.laserorder.backend.dto.request.EngravingParameterDTO;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @Builder
public class OrderResponse {
    private Long id;
    private Long userId;
    private String materialName;
    private String originalImagePath;
    private String finalImagePath;
    private String status;
    private BigDecimal totalCost;
    private EngravingParameterDTO engravingParameters;
    private String laserMachineName;
    private LocalDateTime createdAt;
}
