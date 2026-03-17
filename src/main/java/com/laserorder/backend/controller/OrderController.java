package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.request.RejectOrderRequest;
import com.laserorder.backend.dto.request.UpdateEngravingParameterRequest;
import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.OrderResponse;
import com.laserorder.backend.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Page<OrderResponse>> getAll(
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.success(orderService.getAllOrders(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderResponse> getById(@PathVariable Long id) {
        return ApiResponse.success(orderService.getOrderById(id));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or @userSecurity.isOwner(authentication, #userId)")
    public ApiResponse<List<OrderResponse>> getByUser(@PathVariable Long userId) {
        return ApiResponse.success(orderService.getOrdersByUserId(userId));
    }

    @GetMapping("/phone/{phone}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<OrderResponse>> getByPhone(@PathVariable String phone) {
        return ApiResponse.success(orderService.getOrdersByCustomerPhone(phone));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderResponse> approve(@PathVariable Long id) {
        return ApiResponse.success(orderService.approveOrder(id));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderResponse> reject(
            @PathVariable Long id, 
            @Valid @RequestBody RejectOrderRequest request) {
        return ApiResponse.success(orderService.rejectOrder(id, request.getReason()));
    }

    @PatchMapping("/{id}/engraving-parameters")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderResponse> updateEngravingParameters(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEngravingParameterRequest request) {
        return ApiResponse.success(orderService.updateEngravingParameters(id, request));
    }

    @PostMapping("/{id}/reprocess")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderResponse> reprocess(@PathVariable Long id) {
        return ApiResponse.success(orderService.reprocessOrder(id));
    }
}
