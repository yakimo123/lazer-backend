package com.laserorder.backend.controller;

import com.laserorder.backend.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    
    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> getDashboard(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success("Admin Dashboard - Welcome " + principal.getName()));
    }
    
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> getAllUsers(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success("Admin accessing all users - " + principal.getName()));
    }
}
