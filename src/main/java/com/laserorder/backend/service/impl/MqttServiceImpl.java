package com.laserorder.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.laserorder.backend.service.MqttService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
class MqttServiceImpl implements MqttService {

    private final MessageChannel mqttOutboundChannel;
    private final ObjectMapper objectMapper;

    @Override
    public void publishOrderReady(String orderId, String gcodeUrl, String macAddress) {
        try {
            Map<String, Object> payload = Map.of(
                "command", "START_PRINT",
                "orderId", orderId,
                "gcodeUrl", gcodeUrl
            );
            String jsonMessage = objectMapper.writeValueAsString(payload);
            
            String topic = "lazer/machines/" + macAddress + "/command";
            log.info("Publishing MQTT message for order {}: {} on topic {}", orderId, jsonMessage, topic);
            Message<String> message = MessageBuilder.withPayload(jsonMessage)
                .setHeader(MqttHeaders.TOPIC, topic)
                .setHeader(MqttHeaders.QOS, 1)
                .build();
                
            mqttOutboundChannel.send(message);
        } catch (Exception e) {
            log.error("Failed to publish MQTT message: {}", e.getMessage(), e);
        }
    }
}
