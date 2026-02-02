package com.laserorder.backend.controller;

import com.laserorder.backend.dto.*;
import com.laserorder.backend.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final WalletService walletService;

    @GetMapping("/profile")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<String>> getProfile(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success("User Profile - Welcome " + principal.getName()));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<String>> getOrders(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success("User orders for - " + principal.getName()));
    }

    @GetMapping("/balance")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<BalanceResponse>> getBalance(Principal principal) {
        BalanceResponse response = walletService.getBalance(principal.getName());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/topup")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<TransactionResponse>> topup(@Valid @RequestBody TopupRequest request,
                                                     Principal principal) {
        TransactionResponse response = walletService.topup(principal.getName(), request);
        return ResponseEntity.ok(ApiResponse.success("Topup successful", response));
    }

    @PostMapping("/pay")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<TransactionResponse>> pay(@Valid @RequestBody PaymentRequest request,
                                                    Principal principal) {
        TransactionResponse response = walletService.pay(principal.getName(), request);
        return ResponseEntity.ok(ApiResponse.success("Payment successful", response));
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionHistory(Principal principal) {
        List<TransactionResponse> transactions = walletService.getTransactionHistory(principal.getName());
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }
}
