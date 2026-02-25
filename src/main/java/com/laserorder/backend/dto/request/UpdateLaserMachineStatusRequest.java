package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UpdateLaserMachineStatusRequest {

    @NotBlank
    @Pattern(regexp = "AVAILABLE|BUSY|MAINTENANCE",
             message = "Status must be one of: AVAILABLE, BUSY, MAINTENANCE")
    private String status;
}
