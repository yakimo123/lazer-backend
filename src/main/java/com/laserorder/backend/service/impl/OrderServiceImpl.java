package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.request.UpdateEngravingParameterRequest;
import com.laserorder.backend.dto.response.OrderResponse;

import com.laserorder.backend.entity.EngravingParameter;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Material;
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
    private final EngravingParameterRepository engravingParameterRepository;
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

        // Tự động tạo EngravingParameter từ template của Material
        Material material = pricing.getMaterial();
        if (material.getDefaultPower() != null) {
            EngravingParameter params = EngravingParameter.builder()
                .order(savedOrder)
                .power(material.getDefaultPower())
                .speed(material.getDefaultSpeed())
                .dpi(material.getDefaultDpi())
                .passes(material.getDefaultPasses())
                .mode(material.getDefaultMode())
                .build();
            engravingParameterRepository.save(params);
            savedOrder.setEngravingParameter(params);
            log.info("EngravingParameter auto-created from Material template for order {}", savedOrder.getId());
        } else {
            log.warn("Material '{}' has no default engraving template. EngravingParameter not created for order {}.",
                material.getName(), savedOrder.getId());
        }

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

    @Override
    @Transactional
    public OrderResponse updateEngravingParameters(Long orderId, UpdateEngravingParameterRequest request) {
        log.info("Updating engraving parameters for order {}", orderId);

        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException(
                "Chỉ có thể cập nhật thông số khắc khi đơn hàng đang chờ duyệt (PENDING). Trạng thái hiện tại: " + order.getStatus()
            );
        }

        EngravingParameter params = engravingParameterRepository.findByOrderId(orderId)
            .orElseGet(() -> EngravingParameter.builder().order(order).build());

        params.setPower(request.getPower());
        params.setSpeed(request.getSpeed());
        params.setDpi(request.getDpi());
        params.setPasses(request.getPasses());
        params.setMode(request.getMode());

        EngravingParameter saved = engravingParameterRepository.save(params);
        order.setEngravingParameter(saved);

        log.info("EngravingParameter updated for order {}: power={}, speed={}, dpi={}, passes={}, mode={}",
            orderId, request.getPower(), request.getSpeed(), request.getDpi(), request.getPasses(), request.getMode());

        return orderMapper.toResponse(order);
    }
}
