package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter @Builder
public class MaterialResponse {
    private Long id;
    private String name;
    private String materialType;
    private String materialSource;
    private BigDecimal pricePerUnit;
}
