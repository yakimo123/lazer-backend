package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class RejectOrderRequest {
    @NotBlank(message = "Reason cannot be empty")
    private String reason;
}
