package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class CreatePaymentRequest {
    @NotNull
    private Long orderId;

    @NotNull
    private Long paymentMethodId;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal amount;
}
