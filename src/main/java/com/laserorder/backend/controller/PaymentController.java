package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.PaymentResponse;
import com.laserorder.backend.service.PaymentService;
import com.laserorder.backend.service.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final VnPayService vnPayService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        return ApiResponse.success(paymentService.createPayment(request));
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<List<PaymentResponse>> getByOrder(@PathVariable Long orderId) {
        return ApiResponse.success(paymentService.getPaymentsByOrderId(orderId));
    }

    @PostMapping("/create")
    public ApiResponse<ResponseEntity<?>> createPayment(HttpServletRequest request, @Valid @RequestBody CreatePaymentRequest createPaymentRequest) {
        return ApiResponse.success(ResponseEntity.ok(vnPayService.createPayment(request, createPaymentRequest)));
    }

    @GetMapping("/vnpay-return")
    public ResponseEntity<?> paymentReturn(@RequestParam Map<String,String> params){

        String responseCode = params.get("vnp_ResponseCode");

        if("00".equals(responseCode)){
            return ResponseEntity.ok("Thanh toán thành công");
        }

        return ResponseEntity.badRequest().body("Thanh toán thất bại");
    }
}
