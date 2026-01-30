package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.response.PaymentResponse;

import java.util.List;

public interface PaymentService {
    PaymentResponse createPayment(CreatePaymentRequest request);
    List<PaymentResponse> getPaymentsByOrderId(Long orderId);
}
