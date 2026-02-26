package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @Builder
public class LaserMachineResponse {
    private Long id;
    private String name;
    private String macAddress;
    private String description;
    /** AVAILABLE | BUSY | MAINTENANCE */
    private String status;
}
