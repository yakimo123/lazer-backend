package com.laserorder.backend.job;

import com.laserorder.backend.entity.LaserMachine;
import com.laserorder.backend.repository.LaserMachineRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class MachineMonitorJob {

    private final LaserMachineRepository laserMachineRepository;

    /**
     * Runs every 60 seconds.
     * Checks if any machine hasn't sent a heartbeat in the last 65 seconds
     * and marks them as OFFLINE.
     */
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void checkMachineHeartbeats() {
        log.debug("Running machine heartbeat monitor job...");
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(65);

        List<LaserMachine> allMachines = laserMachineRepository.findAll();
        boolean hasOfflineMachines = false;

        for (LaserMachine machine : allMachines) {
            // Ignore already offline machines
            if ("OFFLINE".equals(machine.getStatus())) {
                continue;
            }

            // If lastSeenAt is null or older than 65s, consider it OFFLINE
            if (machine.getLastSeenAt() == null || machine.getLastSeenAt().isBefore(threshold)) {
                log.warn("Machine {} (ID: {}) has not sent a heartbeat recently. Marking as OFFLINE.",
                    machine.getName(), machine.getId());
                machine.setStatus("OFFLINE");
                hasOfflineMachines = true;
            }
        }

        if (hasOfflineMachines) {
            laserMachineRepository.saveAll(allMachines);
        }
    }
}
