package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @Builder
public class PaymentResponse {
    private Long id;
    private Long orderId;
    private String paymentMethodName;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
}
