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
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.time.LocalDateTime;
import com.laserorder.backend.service.MqttService;

@Component
@RequiredArgsConstructor
@Slf4j
public class MachineStatusListener {

    private final LaserMachineRepository laserMachineRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;
    private final MqttService mqttService;

    @ServiceActivator(inputChannel = "mqttInboundChannel")
    @Transactional
    public void handleMachineStatus(Message<String> message) {
        String payload = message.getPayload();
        log.info("Received machine status update: {}", payload);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = objectMapper.readValue(payload, Map.class);

            Long machineId = getLong(data, "machineId");
            String machineStatus = (String) data.get("status");
            Long orderId = getLong(data, "orderId");
            String orderStatus = (String) data.get("orderStatus");

            if (machineId == null || machineStatus == null) return;

            Optional<LaserMachine> machineOpt = laserMachineRepository.findById(machineId);
            if (machineOpt.isEmpty()) {
                log.warn("Machine {} not found in DB, skipping", machineId);
                return;
            }

            LaserMachine machine = machineOpt.get();

            machine.setStatus(machineStatus);
            machine.setLastSeenAt(LocalDateTime.now());
            laserMachineRepository.save(machine);
            log.info("Machine {} status updated to {}", machineId, machineStatus);

            if (orderId != null && orderStatus != null) {
                Optional<Order> orderOpt = orderRepository.findById(orderId);
                if (orderOpt.isPresent()) {
                    Order order = orderOpt.get();
                    order.setStatus(orderStatus);
                    orderRepository.save(order);
                    log.info("Order {} closed with status {}", orderId, orderStatus);
                } else {
                    log.warn("Order {} not found, skipping update", orderId);
                }
            }

            if ("AVAILABLE".equals(machineStatus)) {
                dispatchNextOrder(machine);
            }

        } catch (Exception e) {
            log.error("Failed to process machine status message: {}", e.getMessage(), e);
        }
    }

    private void dispatchNextOrder(LaserMachine machine) {
        Optional<Order> nextOrderOpt = orderRepository
            .findFirstByLaserMachineIdAndStatusOrderByCreatedAtAsc(
                machine.getId(), "READY_TO_PRINT"
            );

        if (nextOrderOpt.isEmpty()) {
            log.info("Machine {} is AVAILABLE, no queued orders found.", machine.getId());
            return;
        }

        Order nextOrder = nextOrderOpt.get();

        nextOrder.setStatus("PRINTING");
        orderRepository.save(nextOrder);
        orderRepository.flush();

        log.info("Machine {} dispatching Order {}", machine.getId(), nextOrder.getId());
        mqttService.publishOrderReady(
            nextOrder.getId().toString(),
            nextOrder.getGcodeUrl(),
            machine.getMacAddress()
        );
    }

    private Long getLong(Map<String, Object> data, String key) {
        Object val = data.get(key);
        if (val == null) return null;
        return ((Number) val).longValue();
    }
}
