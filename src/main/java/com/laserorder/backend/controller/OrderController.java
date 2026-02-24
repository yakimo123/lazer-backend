package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.OrderResponse;
import com.laserorder.backend.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.success(orderService.createOrder(request));
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<List<OrderResponse>> getByUser(@PathVariable Long userId) {
        return ApiResponse.success(orderService.getOrdersByUserId(userId));
    }

    @GetMapping("/phone/{phone}")
    public ApiResponse<List<OrderResponse>> getByPhone(@PathVariable String phone) {
        return ApiResponse.success(orderService.getOrdersByCustomerPhone(phone));
    }
}
