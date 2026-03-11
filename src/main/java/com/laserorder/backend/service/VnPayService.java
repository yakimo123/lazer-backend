package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.response.PaymentResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

@Service
public interface VnPayService {
    String createPayment(HttpServletRequest request, CreatePaymentRequest createPaymentRequest);
}
