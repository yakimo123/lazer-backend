package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class UpdatePrintPricingRequest {
    @NotNull
    private Long materialId;

    @NotNull
    private String size;

    @NotNull
    private Long laserMachineId;

    @NotNull
    private BigDecimal basePrice;
}
