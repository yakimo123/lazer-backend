package com.laserorder.backend.service;

public interface AsyncOrderProcessingService {
    void processOrder(Long orderId);
}
