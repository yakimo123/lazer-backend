package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class EngravingParameterDTO {
    @NotNull
    private Integer power;
    @NotNull
    private Integer speed;
    @NotNull
    private Integer dpi;
    @NotNull
    private Integer passes;
    @NotNull
    private String mode;
}
