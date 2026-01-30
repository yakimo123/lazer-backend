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

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final EngravingParameterRepository engravingParameterRepository;
    private final UserRepository userRepository;
    private final MaterialRepository materialRepository;
    private final ImageRepository imageRepository;
    private final OrderMapper orderMapper;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order for user: {}", request.getUserId());

        if (!userRepository.existsById(request.getUserId())) {
            throw new RuntimeException("User not found");
        }
        if (!materialRepository.existsById(request.getMaterialId())) {
            throw new RuntimeException("Material not found");
        }
        if (!imageRepository.existsById(request.getOriginalImageId())) {
            throw new RuntimeException("Image not found");
        }

        Order order = orderMapper.toEntity(request);
        order.setUser(userRepository.getReferenceById(request.getUserId()));
        order.setMaterial(materialRepository.getReferenceById(request.getMaterialId()));
        order.setOriginalImage(imageRepository.getReferenceById(request.getOriginalImageId()));
        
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
}
