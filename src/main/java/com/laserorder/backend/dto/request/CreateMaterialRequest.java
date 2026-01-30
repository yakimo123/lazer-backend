package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class CreateMaterialRequest {
    @NotBlank
    private String name;

    @NotNull
    private Long materialTypeId;

    @NotNull
    private Long materialSourceId;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal pricePerUnit;
}
