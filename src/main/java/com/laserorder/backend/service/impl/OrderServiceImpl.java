package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.response.OrderResponse;

import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.entity.PrintPricing;
import com.laserorder.backend.mapper.OrderMapper;
import com.laserorder.backend.repository.*;
import com.laserorder.backend.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final PrintPricingRepository printPricingRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order with printPricingId={}, imageId={}", request.getPrintPricingId(), request.getImageId());

        // Validate user if provided (logged-in user, not guest)
        if (request.getUserId() != null && !userRepository.existsById(request.getUserId())) {
            throw new RuntimeException("User not found: " + request.getUserId());
        }

        // Resolve pricing rule — determines material, machine, size, and price
        PrintPricing pricing = printPricingRepository.findById(request.getPrintPricingId())
            .orElseThrow(() -> new RuntimeException("PrintPricing not found: " + request.getPrintPricingId()));

        // Validate that the single image exists
        Image image = imageRepository.findById(request.getImageId())
            .orElseThrow(() -> new RuntimeException("Image not found: " + request.getImageId()));

        // Build and save order
        Order order = Order.builder()
            .customerName(request.getCustomerName())
            .customerPhone(request.getCustomerPhone())
            .material(pricing.getMaterial())
            .laserMachine(pricing.getLaserMachine())
            .size(pricing.getSize())
            .images(Set.of(image))
            .totalCost(pricing.getPrice())
            .status("PENDING")
            .build();

        if (request.getUserId() != null) {
            order.setUser(userRepository.getReferenceById(request.getUserId()));
        }

        Order savedOrder = orderRepository.save(order);
        log.info("Order {} created with status PENDING, totalCost={}", savedOrder.getId(), pricing.getPrice());

        // Trigger async image → G-code processing
        applicationEventPublisher.publishEvent(
            new com.laserorder.backend.event.OrderCreatedEvent(this, savedOrder.getId())
        );

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    public List<OrderResponse> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserId(userId).stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getOrdersByCustomerPhone(String customerPhone) {
        return orderRepository.findByCustomerPhone(customerPhone).stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());
    }
}
