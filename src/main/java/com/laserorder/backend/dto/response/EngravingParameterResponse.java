package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @Builder
public class EngravingParameterResponse {
    private Integer power;
    private Integer speed;
    private Integer dpi;
    private Integer passes;
    private String mode;
}
