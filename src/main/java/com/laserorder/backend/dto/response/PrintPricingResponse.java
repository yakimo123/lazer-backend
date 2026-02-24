package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter @Builder
public class PrintPricingResponse {
    private Long id;
    private String materialName;
    private String size;
    private String laserMachineName;
    private BigDecimal price;
}
