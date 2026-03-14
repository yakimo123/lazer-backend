package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter @Builder
public class MaterialResponse {
    private Long id;
    private String name;
    private String color;
    private String imageUrl;
    private String description;
    private BigDecimal pricePerUnit;

    // Mẫu thông số khắc mặc định
    private Integer defaultPower;
    private Integer defaultSpeed;
    private Integer defaultDpi;
    private Integer defaultPasses;
    private String defaultMode;
}

