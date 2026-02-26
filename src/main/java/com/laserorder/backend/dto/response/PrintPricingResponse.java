package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter @Builder
public class PrintPricingResponse {
    private Long id;
    private MaterialResponse material;
    private LaserMachineResponse laserMachine;
    private String size;
    private BigDecimal basePrice;
}
