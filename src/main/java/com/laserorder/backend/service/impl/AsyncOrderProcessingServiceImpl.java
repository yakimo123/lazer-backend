package com.laserorder.backend.service.impl;

import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.repository.OrderRepository;
import com.laserorder.backend.service.AsyncOrderProcessingService;
import com.laserorder.backend.service.CommandExecuteService;
import com.laserorder.backend.service.MqttService;
import com.laserorder.backend.service.R2StorageService;
import com.laserorder.backend.service.SvgPostProcessorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
class AsyncOrderProcessingServiceImpl implements AsyncOrderProcessingService {

    private final OrderRepository orderRepository;
    private final R2StorageService r2StorageService;
    private final CommandExecuteService commandExecuteService;
    private final MqttService mqttService;
    private final SvgPostProcessorService svgPostProcessorService;

    @Override
    @Transactional
    public void processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("Order {} not found for processing", orderId);
            return;
        }

        try {
            order.setStatus("PROCESSING_IMAGE");
            orderRepository.saveAndFlush(order);

            if (order.getImages() == null || order.getImages().isEmpty()) {
                throw new RuntimeException("No images found for order");
            }

            Image firstImage = order.getImages().iterator().next();
            log.info("Downloading image from URL: {}", firstImage.getFilePath());
            byte[] imageBytes = downloadFromUrl(firstImage.getFilePath());

            String tempPrefix = UUID.randomUUID().toString();
            Path pngPath = Files.createTempFile("vtracer_in_" + tempPrefix, ".png");
            Path svgPath = Files.createTempFile("vtracer_out_" + tempPrefix, ".svg");
            Path gcodePath = Files.createTempFile("gcode_out_" + tempPrefix, ".gcode");

            Files.write(pngPath, imageBytes);

            // Step 1: PNG -> SVG via vtracer (preset: bw, mode: spline, filter speckle: 5)
            log.info("Converting PNG to SVG for order {}", orderId);
            String[] vtracerCmd = {
                "vtracer",
                "--input", pngPath.toString(),
                "--output", svgPath.toString(),
                "--preset", "bw",
                "--mode", "spline",
                "--filter_speckle", "5"
            };
            boolean vtracerSuccess = commandExecuteService.executeCommand(vtracerCmd, null, 60);
            if (!vtracerSuccess) {
                throw new RuntimeException("Failed to convert PNG to SVG via vtracer");
            }

            // Step 1.5: Post-process SVG to inject viewBox if missing (vtracer doesn't always add it)
            log.info("Post-processing SVG to ensure viewBox for order {}", orderId);
            svgPostProcessorService.ensureViewBox(svgPath);

            // Step 2: SVG -> G-code via svg2gcode (dimensions from order.size, e.g. "100x60")
            String dimensions = order.getSize(); // e.g. "100x60"
            log.info("Converting SVG to Gcode for order {} with dimensions {}", orderId, dimensions);
            String[] svg2gcodeCmd = {
                "svg2gcode", svgPath.toString(),
                "--dimensions", dimensions,
                "--feedrate", "1200",
                "--on", "M3 S1000",
                "--off", "M5",
                "--out", gcodePath.toString()
            };
            boolean gcodeSuccess = commandExecuteService.executeCommand(svg2gcodeCmd, null, 60);
            if (!gcodeSuccess) {
                throw new RuntimeException("Failed to convert SVG to Gcode");
            }

            log.info("Uploading Gcode to R2 for order {}", orderId);
            byte[] gcodeBytes = Files.readAllBytes(gcodePath);
            String folder = "orders/gcode/" + orderId;
            String fileName = tempPrefix + ".gcode";
            String fileKey = r2StorageService.uploadBytes(gcodeBytes, folder, fileName, "text/plain");
            String publicUrl = r2StorageService.getPublicUrl(fileKey);

            log.info("Updating order {} to READY_TO_PRINT", orderId);
            order.setGcodeUrl(publicUrl);
            order.setStatus("READY_TO_PRINT");
            orderRepository.save(order);

            // Fetch machine status
            com.laserorder.backend.entity.LaserMachine machine = order.getLaserMachine();
            if ("AVAILABLE".equals(machine.getStatus())) {
                log.info("Machine {} is AVAILABLE. Dispatching immediately.", machine.getMacAddress());
                mqttService.publishOrderReady(orderId.toString(), publicUrl, machine.getMacAddress());
            } else {
                log.info("Machine {} is currently {}. Order {} queued as READY_TO_PRINT.", machine.getMacAddress(), machine.getStatus(), orderId);
            }

            // Cleanup temp files
            Files.deleteIfExists(pngPath);
            Files.deleteIfExists(svgPath);
            Files.deleteIfExists(gcodePath);
            log.info("Order {} processing complete — G-code published to machine via MQTT", orderId);

        } catch (Exception e) {
            log.error("Error processing order {}: {}", orderId, e.getMessage(), e);
            order.setStatus("FAILED_PROCESSING");
            orderRepository.save(order);
        }
    }

    private byte[] downloadFromUrl(String url) throws Exception {
        try (InputStream in = URI.create(url).toURL().openStream()) {
            return in.readAllBytes();
        }
    }
}
