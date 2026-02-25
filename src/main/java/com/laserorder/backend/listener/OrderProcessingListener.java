package com.laserorder.backend.listener;

import com.laserorder.backend.event.OrderCreatedEvent;
import com.laserorder.backend.service.AsyncOrderProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderProcessingListener {

    private final AsyncOrderProcessingService asyncOrderProcessingService;

    @Async("imageProcessingExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreatedEvent(OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent for orderId: {}", event.getOrderId());
        try {
            asyncOrderProcessingService.processOrder(event.getOrderId());
        } catch (Exception e) {
            log.error("Error processing order (event listener catch): {}", e.getMessage(), e);
        }
    }
}
