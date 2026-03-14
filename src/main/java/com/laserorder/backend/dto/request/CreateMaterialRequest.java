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

    private String color;

    private String imageUrl;

    private String description;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal pricePerUnit;

    // Optional: mẫu thông số khắc mặc định cho loại vật liệu này
    private Integer defaultPower;
    private Integer defaultSpeed;
    private Integer defaultDpi;
    private Integer defaultPasses;
    private String defaultMode;
}
