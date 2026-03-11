package com.laserorder.backend.service.impl;

import com.laserorder.backend.entity.EngravingParameter;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.repository.EngravingParameterRepository;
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

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncOrderProcessingServiceImpl implements AsyncOrderProcessingService {

    private final OrderRepository orderRepository;
    private final EngravingParameterRepository engravingParameterRepository;
    private final R2StorageService r2StorageService;
    private final CommandExecuteService commandExecuteService;
    private final MqttService mqttService;
    private final SvgPostProcessorService svgPostProcessorService;

    // Giá trị fallback an toàn khi Order chưa có EngravingParameter
    private static final int DEFAULT_FEEDRATE = 1200;  // mm/min
    private static final int DEFAULT_POWER    = 50;    // 50% → S500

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
            String imageExt = extractExtension(firstImage.getFilePath());
            Path pngPath = Files.createTempFile("vtracer_in_" + tempPrefix, imageExt);
            Path svgPath = Files.createTempFile("vtracer_out_" + tempPrefix, ".svg");
            Path gcodePath = Files.createTempFile("gcode_out_" + tempPrefix, ".gcode");

            Files.write(pngPath, imageBytes);

            // Step 1: PNG -> SVG via vtracer
            log.info("Converting PNG to SVG for order {}", orderId);
            byte[] svgBytes = convertPngToSvg(pngPath, svgPath);
            if (svgBytes == null) {
                throw new RuntimeException("Failed to convert PNG to SVG via vtracer");
            }

            // Step 1.5: Post-process SVG to inject physical dimensions (vtracer outputs pixels)
            String dimensions = order.getSize(); // e.g. "100x60"
            log.info("Post-processing SVG to ensure physical dimensions for order {}", orderId);
            svgPostProcessorService.ensurePhysicalDimensions(svgPath, dimensions);

            // Step 2: SVG → G-code via svg2gcode
            // Lấy thông số từ EngravingParameter của Order
            EngravingParameter engParams = engravingParameterRepository.findByOrderId(orderId).orElse(null);

            int feedrate;
            int spindleSpeed; // S-value: GRBL range 0–1000

            if (engParams != null && engParams.getSpeed() != null && engParams.getPower() != null) {
                feedrate     = engParams.getSpeed();
                spindleSpeed = engParams.getPower() * 10; // power 80% → S800
                log.info("Order {} — using EngravingParameter: speed={}mm/min, power={}% (S{})",
                    orderId, feedrate, engParams.getPower(), spindleSpeed);
            } else {
                feedrate     = DEFAULT_FEEDRATE;
                spindleSpeed = DEFAULT_POWER * 10;
                log.warn("Order {} has no EngravingParameter. Using fallback: feedrate={}, spindleSpeed=S{}",
                    orderId, feedrate, spindleSpeed);
            }

            log.info("Converting SVG to Gcode for order {} with dimensions {}", orderId, dimensions);
            String[] svg2gcodeCmd = {
                "svg2gcode",                 svgPath.toString(),
                "--dimensions",              dimensions,
                "--origin",                  "10,10",
                "--feedrate",                String.valueOf(feedrate),
                "--tolerance",               "0.1",
                "--on",                      "M4 S" + spindleSpeed,
                "--off",                     "M5",
                "--begin",                   "G21;G90",
                "--end",                     "M5;G0 X0 Y0",
                "--circular-interpolation",  "false",
                "--newline-before-comment",  "true",
                "--out",                     gcodePath.toString()
            };
            boolean gcodeSuccess = commandExecuteService.executeCommand(svg2gcodeCmd, null, 60);
            if (!gcodeSuccess) {
                throw new RuntimeException("Failed to convert SVG to Gcode");
            }

            // Step 2.5: Round G-code coordinates to 3 decimal places
            log.info("Rounding G-code coordinates to 3 decimal places for order {}", orderId);
            roundGcodeCoordinates(gcodePath);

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

    @Override
    public byte[] downloadFromUrl(String url) throws Exception {
        try (InputStream in = URI.create(url).toURL().openStream()) {
            return in.readAllBytes();
        }
    }

    /**
     * Rounds all floating-point numbers with 4+ decimal digits in a G-code file to 3 decimal places.
     * Equivalent to the Python regex:
     *   re.sub(r'(\d+\.\d{4,})', lambda m: f'{float(m.group()):.3f}', content)
     */
    private void roundGcodeCoordinates(Path gcodePath) throws IOException {
        String content = Files.readString(gcodePath);
        Pattern pattern = Pattern.compile("(\\d+\\.\\d{4,})");
        Matcher matcher = pattern.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            double value = Double.parseDouble(matcher.group(1));
            // WARNING: Must use Locale.US to force '.' decimal separator instead of ','
            // GRBL firmware will crash with error:1 if it sees commas.
            matcher.appendReplacement(sb, String.format(java.util.Locale.US, "%.3f", value));
        }
        matcher.appendTail(sb);
        Files.writeString(gcodePath, sb.toString());
        log.info("Rounded G-code coordinates to 3 decimal places: {}", gcodePath.getFileName());
    }

    /**
     * Extracts the file extension (including the dot) from a URL or file path.
     * Falls back to ".png" if no recognisable extension is found.
     * Example: "https://cdn.example.com/img.jpg?v=1" → ".jpg"
     */
    private String extractExtension(String url) {
        // Strip query string / fragment before looking for extension
        String path = url.split("[?#]")[0];
        int lastDot = path.lastIndexOf('.');
        if (lastDot < 0 || lastDot == path.length() - 1) {
            return ".png"; // fallback
        }
        String ext = path.substring(lastDot).toLowerCase();
        // Only trust known image extensions; otherwise fallback
        return ext.matches("\\.(png|jpg|jpeg|bmp|tiff|webp)") ? ext : ".png";
    }
    @Override
    public byte[] convertPngToSvg(Path pngPath, Path svgPath) {
        log.info("Executing vtracer: {} -> {}", pngPath, svgPath);
        String[] vtracerCmd = {
            "vtracer",
            "--input",             pngPath.toString(),
            "--output",            svgPath.toString(),
            "--colormode",         "bw",
            "--preset",            "bw",
            "--mode",              "spline",
            "--filter_speckle",    "10",
            "--corner_threshold",  "60",
            "--path_precision",    "3"
        };
        boolean success = commandExecuteService.executeCommand(vtracerCmd, null, 60);
        if (success) {
            try {
                return Files.readAllBytes(svgPath);
            } catch (IOException e) {
                log.error("Failed to read generated SVG file: {}", e.getMessage());
            }
        }
        return null;
    }
}
