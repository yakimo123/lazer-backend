package com.laserorder.backend.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UpdateLaserMachineRequest {
    private String name;
    private String macAddress;
    private String description;
}
