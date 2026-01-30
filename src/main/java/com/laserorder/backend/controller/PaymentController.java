package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.response.ApiResponse;
import com.laserorder.backend.dto.response.PaymentResponse;
import com.laserorder.backend.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        return ApiResponse.success(paymentService.createPayment(request));
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<List<PaymentResponse>> getByOrder(@PathVariable Long orderId) {
        return ApiResponse.success(paymentService.getPaymentsByOrderId(orderId));
    }
}
