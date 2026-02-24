package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.response.OrderResponse;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(CreateOrderRequest request);
    List<OrderResponse> getOrdersByUserId(Long userId);
    List<OrderResponse> getOrdersByCustomerPhone(String customerPhone);
}
