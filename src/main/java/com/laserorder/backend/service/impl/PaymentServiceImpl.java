package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.response.PaymentResponse;
import com.laserorder.backend.entity.Payment;
import com.laserorder.backend.mapper.PaymentMapper;
import com.laserorder.backend.repository.OrderRepository;
import com.laserorder.backend.repository.PaymentMethodRepository;
import com.laserorder.backend.repository.PaymentRepository;
import com.laserorder.backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final PaymentMapper paymentMapper;

    @Override
    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        log.info("Creating payment for order: {}", request.getOrderId());

        if (!orderRepository.existsById(request.getOrderId())) {
            throw new RuntimeException("Order not found");
        }
        if (!paymentMethodRepository.existsById(request.getPaymentMethodId())) {
            throw new RuntimeException("Payment Method not found");
        }

        Payment payment = paymentMapper.toEntity(request);
        payment.setOrder(orderRepository.getReferenceById(request.getOrderId()));
        payment.setPaymentMethod(paymentMethodRepository.getReferenceById(request.getPaymentMethodId()));

        return paymentMapper.toResponse(paymentRepository.save(payment));
    }

    @Override
    public List<PaymentResponse> getPaymentsByOrderId(Long orderId) {
        return paymentRepository.findByOrderId(orderId).stream()
            .map(paymentMapper::toResponse)
            .collect(Collectors.toList());
    }
}
