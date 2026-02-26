package com.laserorder.backend.service;

public interface MqttService {
    void publishOrderReady(String orderId, String gcodeUrl, String macAddress);
}
