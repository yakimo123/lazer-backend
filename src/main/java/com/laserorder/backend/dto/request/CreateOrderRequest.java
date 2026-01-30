package com.laserorder.backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateOrderRequest {
    @NotNull
    private Long userId;
    @NotNull
    private Long materialId;
    @NotNull
    private Long originalImageId;

    // Optional: Machine might be assigned by system or admin, but let's allow user selection if needed
    // or just assume pending assignment. ERD shows assigned_to -> LaserMachine
    // Let's assume initially it's null (unassigned) or auto-assigned.
    // I will exclude it from User request for now, or make optional.

    @NotNull
    @Valid
    private EngravingParameterDTO engravingParameters;
}
