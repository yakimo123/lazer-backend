package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.request.UpdateEngravingParameterRequest;
import com.laserorder.backend.dto.response.OrderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(CreateOrderRequest request);
    Page<OrderResponse> getAllOrders(String status, Pageable pageable);
    List<OrderResponse> getOrdersByUserId(Long userId);
    List<OrderResponse> getOrdersByCustomerPhone(String customerPhone);
    OrderResponse getOrderById(Long id);
    OrderResponse approveOrder(Long id);
    OrderResponse rejectOrder(Long id, String reason);
    OrderResponse updateEngravingParameters(Long orderId, UpdateEngravingParameterRequest request);
    OrderResponse reprocessOrder(Long id);
}
