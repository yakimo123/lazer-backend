package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.response.OrderResponse;
import com.laserorder.backend.entity.EngravingParameter;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.mapper.OrderMapper;
import com.laserorder.backend.repository.*;
import com.laserorder.backend.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import com.laserorder.backend.entity.PrintPricing;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final EngravingParameterRepository engravingParameterRepository;
    private final UserRepository userRepository;
    private final MaterialRepository materialRepository;
    private final LaserMachineRepository laserMachineRepository;
    private final ImageRepository imageRepository;
    private final PrintPricingRepository printPricingRepository;
    private final OrderMapper orderMapper;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order...");

        if (request.getUserId() != null && !userRepository.existsById(request.getUserId())) {
            throw new RuntimeException("User not found");
        }
        if (!materialRepository.existsById(request.getMaterialId())) {
            throw new RuntimeException("Material not found");
        }
        if (!laserMachineRepository.existsById(request.getLaserMachineId())) {
            throw new RuntimeException("Laser machine not found");
        }
        if (request.getImageIds() == null || request.getImageIds().isEmpty()) {
            throw new RuntimeException("At least one image is required");
        }
        List<com.laserorder.backend.entity.Image> images = imageRepository.findAllById(request.getImageIds());
        if (images.size() != request.getImageIds().size()) {
            throw new RuntimeException("Some images were not found");
        }

        PrintPricing pricing = printPricingRepository
            .findByMaterialIdAndSizeAndLaserMachineId(request.getMaterialId(), request.getSize(), request.getLaserMachineId())
            .orElseThrow(() -> new RuntimeException("Pricing not found for this configuration"));

        BigDecimal totalCost = pricing.getPrice().multiply(new BigDecimal(images.size()));

        Order order = orderMapper.toEntity(request);
        if (request.getUserId() != null) {
            order.setUser(userRepository.getReferenceById(request.getUserId()));
        }
        order.setMaterial(materialRepository.getReferenceById(request.getMaterialId()));
        order.setLaserMachine(laserMachineRepository.getReferenceById(request.getLaserMachineId()));
        order.setImages(new java.util.HashSet<>(images));
        order.setTotalCost(totalCost);
        
        Order savedOrder = orderRepository.save(order);

        // Save Engraving Params
        EngravingParameter params = orderMapper.toEngravingEntity(request.getEngravingParameters());
        params.setOrder(savedOrder);
        engravingParameterRepository.save(params);

        // Populate response with params
        OrderResponse response = orderMapper.toResponse(savedOrder);
        response.setEngravingParameters(orderMapper.toEngravingDTO(params));
        
        return response;
    }

    @Override
    public List<OrderResponse> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserId(userId).stream()
            .map(order -> {
                OrderResponse res = orderMapper.toResponse(order);
                engravingParameterRepository.findByOrderId(order.getId())
                    .ifPresent(params -> res.setEngravingParameters(orderMapper.toEngravingDTO(params)));
                return res;
            })
            .collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getOrdersByCustomerPhone(String customerPhone) {
        return orderRepository.findByCustomerPhone(customerPhone).stream()
            .map(order -> {
                OrderResponse res = orderMapper.toResponse(order);
                engravingParameterRepository.findByOrderId(order.getId())
                    .ifPresent(params -> res.setEngravingParameters(orderMapper.toEngravingDTO(params)));
                return res;
            })
            .collect(Collectors.toList());
    }
}
