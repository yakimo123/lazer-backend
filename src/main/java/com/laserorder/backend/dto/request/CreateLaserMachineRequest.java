package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateLaserMachineRequest {

    @NotBlank
    private String name;

    private String macAddress;

    private String description;
}
