package com.laserorder.backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    
    private Long id;
    
    private String email;
    
    private String password;
    
    private Role role;
    
    private BigDecimal balance;
    
    private LocalDateTime createdAt;
}
