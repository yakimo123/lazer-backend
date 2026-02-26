package com.laserorder.backend.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.laserorder.backend.entity.LaserMachine;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.repository.LaserMachineRepository;
import com.laserorder.backend.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.time.LocalDateTime;
import com.laserorder.backend.service.MqttService;

/**
 * Listens to MQTT messages from the laser machine PC on topic: lazer/machines/status
 *
 * Expected payload (JSON):
 * {
 *   "machineId": 1,
 *   "status": "BUSY",          // BUSY when machine starts printing, AVAILABLE when done
 *   "orderId": 123,
 *   "orderStatus": "PRINTED"   // Optional: PRINTED | FAILED — only sent when job completes
 * }
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MachineStatusListener {

    private final LaserMachineRepository laserMachineRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;
    private final MqttService mqttService;

    @ServiceActivator(inputChannel = "mqttInboundChannel")
    public void handleMachineStatus(Message<String> message) {
        String payload = message.getPayload();
        log.info("Received machine status update: {}", payload);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = objectMapper.readValue(payload, Map.class);

            Long machineId = getLong(data, "machineId");
            String machineStatus = (String) data.get("status");
            Long orderId = getLong(data, "orderId");
            String orderStatus = (String) data.get("orderStatus"); // nullable

            // Update machine status and heartbeat
            if (machineId != null && machineStatus != null) {
                Optional<LaserMachine> machineOpt = laserMachineRepository.findById(machineId);
                if (machineOpt.isPresent()) {
                    LaserMachine machine = machineOpt.get();
                    machine.setStatus(machineStatus);
                    machine.setLastSeenAt(LocalDateTime.now());
                    laserMachineRepository.save(machine);
                    log.info("Machine {} status updated to {} and lastSeenAt updated.", machineId, machineStatus);
                    
                    // Dispatcher Queue Logic: If machine is AVAILABLE, dispatch next order
                    if ("AVAILABLE".equals(machineStatus)) {
                        Optional<Order> nextOrderOpt = orderRepository.findFirstByLaserMachineIdAndStatusOrderByCreatedAtAsc(machineId, "READY_TO_PRINT");
                        if (nextOrderOpt.isPresent()) {
                            Order nextOrder = nextOrderOpt.get();
                            log.info("Machine {} is AVAILABLE. Dispatching queued order {} now.", machineId, nextOrder.getId());
                            mqttService.publishOrderReady(nextOrder.getId().toString(), nextOrder.getGcodeUrl(), machine.getMacAddress());
                        } else {
                            log.info("Machine {} is AVAILABLE, but no queued orders were found.", machineId);
                        }
                    }

                } else {
                    log.warn("Machine {} not found in DB, skipping status update", machineId);
                }
            }

            // Update order status if provided (PRINTED / FAILED)
            if (orderId != null && orderStatus != null) {
                Optional<Order> orderOpt = orderRepository.findById(orderId);
                if (orderOpt.isPresent()) {
                    Order order = orderOpt.get();
                    order.setStatus(orderStatus);
                    orderRepository.save(order);
                    log.info("Order {} status updated to {}", orderId, orderStatus);
                } else {
                    log.warn("Order {} not found in DB, skipping order status update", orderId);
                }
            }

        } catch (Exception e) {
            log.error("Failed to process machine status message: {}", e.getMessage(), e);
        }
    }

    private Long getLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        return ((Number) val).longValue();
    }
}
