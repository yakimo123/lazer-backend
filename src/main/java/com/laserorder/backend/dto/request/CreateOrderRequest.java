package com.laserorder.backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class CreateOrderRequest {
    private Long userId; // Nullable for guest

    private String customerName;

    private String customerPhone;

    @NotNull
    private Long materialId;

    @NotNull
    private Long laserMachineId;

    @NotNull
    private List<Long> imageIds;

    @NotNull
    private String size;

    @NotNull
    @Valid
    private EngravingParameterDTO engravingParameters;
}
