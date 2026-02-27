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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
            .shippingAddress(request.getShippingAddress())
            .material(pricing.getMaterial())
            .laserMachine(pricing.getLaserMachine())
            .size(pricing.getSize())
            .images(Set.of(image))
            .totalAmount(pricing.getBasePrice())
            .status("PENDING")
            .build();

        if (request.getUserId() != null) {
            order.setUser(userRepository.getReferenceById(request.getUserId()));
        }

        Order savedOrder = orderRepository.save(order);
        log.info("Order {} created with status PENDING, totalAmount={}. Awaiting admin approval.", savedOrder.getId(), pricing.getBasePrice());

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable)
            .map(orderMapper::toResponse);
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

    @Override
    public OrderResponse getOrderById(Long id) {
        return orderRepository.findById(id)
            .map(orderMapper::toResponse)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));
    }

    @Override
    @Transactional
    public OrderResponse approveOrder(Long id) {
        log.info("Approving order {}", id);
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("Only PENDING orders can be approved. Current status: " + order.getStatus());
        }

        order.setStatus("PROCESSING_IMAGE");
        order.setRejectionReason(null);
        Order savedOrder = orderRepository.save(order);

        // Trigger async image → G-code processing now that admin has approved
        applicationEventPublisher.publishEvent(
            new com.laserorder.backend.event.OrderCreatedEvent(this, savedOrder.getId())
        );

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse rejectOrder(Long id, String reason) {
        log.info("Rejecting order {} with reason: {}", id, reason);
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("Only PENDING orders can be rejected. Current status: " + order.getStatus());
        }

        order.setStatus("REJECTED");
        order.setRejectionReason(reason);
        Order savedOrder = orderRepository.save(order);

        return orderMapper.toResponse(savedOrder);
    }
}
