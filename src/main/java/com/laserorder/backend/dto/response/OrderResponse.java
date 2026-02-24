package com.laserorder.backend.dto.response;

import com.laserorder.backend.dto.request.EngravingParameterDTO;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Setter @Builder
public class OrderResponse {
    private Long id;
    private Long userId;
    private String customerName;
    private String customerPhone;
    private String materialName;
    private List<String> imagePaths;
    private String status;
    private BigDecimal totalCost;
    private EngravingParameterDTO engravingParameters;
    private String laserMachineName;
    private String size;
    private LocalDateTime createdAt;
}
