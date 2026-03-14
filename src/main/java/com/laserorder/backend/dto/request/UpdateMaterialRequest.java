package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class UpdateMaterialRequest {
    private String name;
    private String color;
    private String imageUrl;
    private String description;

    @DecimalMin("0.0")
    private BigDecimal pricePerUnit;

    // Optional: cập nhật mẫu thông số khắc
    private Integer defaultPower;
    private Integer defaultSpeed;
    private Integer defaultDpi;
    private Integer defaultPasses;
    private String defaultMode;
}
