package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @Builder
public class UserResponse {
    private Long id;
    private String email;
    private BigDecimal balance;
    private String role;
    private LocalDateTime createdAt;
}
