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
import java.util.Locale;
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

    private static final int DEFAULT_FEEDRATE = 1200;
    private static final int DEFAULT_POWER    = 50;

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

            Image imageToProcess = order.getImages().stream()
                    .filter(img -> "PRINT_IMAGE".equalsIgnoreCase(img.getImageType()))
                    .findFirst()
                    .orElse(order.getImages().iterator().next());

            log.info("Downloading image from URL: {}", imageToProcess.getFilePath());
            byte[] imageBytes = downloadFromUrl(imageToProcess.getFilePath());

            String tempPrefix = UUID.randomUUID().toString();
            String imageExt   = extractExtension(imageToProcess.getFilePath());
            Path pngPath   = Files.createTempFile("vtracer_in_"  + tempPrefix, imageExt);
            Path svgPath   = Files.createTempFile("vtracer_out_" + tempPrefix, ".svg");
            Path gcodePath = Files.createTempFile("gcode_out_"   + tempPrefix, ".gcode");

            Files.write(pngPath, imageBytes);

            // ── Step 1: PNG → SVG via vtracer ────────────────────────────────
            log.info("Converting PNG to SVG for order {}", orderId);
            byte[] svgBytes = convertPngToSvg(pngPath, svgPath);
            if (svgBytes == null) {
                throw new RuntimeException("Failed to convert PNG to SVG via vtracer");
            }

            // ── Step 1.5: Parse target dimensions từ order ───────────────────
            // rawSize ví dụ "100x60" (mm)
            String rawSize = order.getSize();
            double targetW = 100, targetH = 100; // fallback
            if (rawSize != null && rawSize.toLowerCase().contains("x")) {
                String[] parts = rawSize.toLowerCase().split("x");
                if (parts.length == 2) {
                    try {
                        targetW = Double.parseDouble(parts[0].trim());
                        targetH = Double.parseDouble(parts[1].trim());
                    } catch (NumberFormatException e) {
                        log.warn("Cannot parse order size '{}', using fallback 100x100mm", rawSize);
                    }
                }
            }
            log.info("Order {} target dimensions: {}x{}mm", orderId, targetW, targetH);

            // ── Step 1.6: Inject viewBox + fit-within dimensions vào SVG ─────
            // Trả về effective dimensions đã clamp (không bao giờ vượt target)
            double[] effective = injectViewBoxAndFitWithin(svgPath, targetW, targetH);
            double effectiveW = effective[0]; // mm, ≤ targetW
            double effectiveH = effective[1]; // mm, ≤ targetH

            // dimensions string dùng cho svg2gcode
            String dimensions = String.format(Locale.US, "%.3fmm,%.3fmm", effectiveW, effectiveH);
            log.info("Effective svg2gcode dimensions for order {}: {}", orderId, dimensions);

            // ── Step 2: SVG → G-code via svg2gcode ───────────────────────────
            EngravingParameter engParams = engravingParameterRepository.findByOrderId(orderId).orElse(null);

            int feedrate;
            int spindleSpeed;
            int passes = 1;

            if (engParams != null && engParams.getSpeed() != null && engParams.getPower() != null) {
                feedrate     = engParams.getSpeed();
                spindleSpeed = engParams.getPower() * 10;
                if (engParams.getPasses() != null && engParams.getPasses() > 0) {
                    passes = engParams.getPasses();
                }
                log.info("Order {} — EngravingParameter: speed={}mm/min, power={}% (S{}), passes={}",
                        orderId, feedrate, engParams.getPower(), spindleSpeed, passes);
            } else {
                feedrate     = DEFAULT_FEEDRATE;
                spindleSpeed = DEFAULT_POWER * 10;
                log.warn("Order {} has no EngravingParameter. Fallback: feedrate={}, S{}, passes={}",
                        orderId, feedrate, spindleSpeed, passes);
            }

            log.info("Converting SVG to Gcode for order {} with dimensions {}", orderId, dimensions);
            String[] svg2gcodeCmd = {
                    "svg2gcode",                svgPath.toString(),
                    "--dimensions",             dimensions,
                    "--origin",                 "10,10",
                    "--feedrate",               String.valueOf(feedrate),
                    "--tolerance",              "0.01",
                    "--on",                     "M4 S" + spindleSpeed,
                    "--off",                    "M5",
                    "--begin",                  "G21;G90",
                    "--end",                    "M5;G0 X0 Y0",
                    "--circular-interpolation", "false",
                    "--newline-before-comment", "true",
                    "--out",                    gcodePath.toString()
            };
            boolean gcodeSuccess = commandExecuteService.executeCommand(svg2gcodeCmd, null, 60);
            if (!gcodeSuccess) {
                throw new RuntimeException("Failed to convert SVG to Gcode");
            }

            // ── Step 2.5: Round G-code coordinates ───────────────────────────
            log.info("Rounding G-code coordinates for order {}", orderId);
            roundGcodeCoordinates(gcodePath);

            // ── Step 2.6: Safety check — gcode không được vượt target dimension
            assertGcodeWithinBounds(gcodePath, targetW, targetH);

            // ── Step 2.7: Multi-pass duplication ─────────────────────────────
            if (passes > 1) {
                log.info("Duplicating G-code for {} passes for order {}", passes, orderId);
                duplicateGcodePasses(gcodePath, passes);
            }

            // ── Step 3: Upload G-code + SVG lên R2 ───────────────────────────
            log.info("Uploading Gcode to R2 for order {}", orderId);
            byte[] gcodeBytes = Files.readAllBytes(gcodePath);
            String fileKey  = r2StorageService.uploadBytes(gcodeBytes,
                    "orders/gcode/" + orderId, tempPrefix + ".gcode", "text/plain");
            String publicUrl = r2StorageService.getPublicUrl(fileKey);

            log.info("Uploading SVG to R2 for order {}", orderId);
            byte[] finalSvgBytes = Files.readAllBytes(svgPath);
            String svgFileKey  = r2StorageService.uploadBytes(finalSvgBytes,
                    "orders/svg/" + orderId, tempPrefix + ".svg", "image/svg+xml");
            String publicSvgUrl = r2StorageService.getPublicUrl(svgFileKey);

            order.setGcodeUrl(publicUrl);
            order.setSvgUrl(publicSvgUrl);
            order.setStatus("READY_TO_PRINT");
            orderRepository.save(order);
            log.info("Order {} → READY_TO_PRINT", orderId);

            // ── Step 4: Dispatch tới máy nếu AVAILABLE ───────────────────────
            com.laserorder.backend.entity.LaserMachine machine = order.getLaserMachine();
            if ("AVAILABLE".equals(machine.getStatus())) {
                log.info("Machine {} AVAILABLE — dispatching order {}", machine.getMacAddress(), orderId);
                mqttService.publishOrderReady(orderId.toString(), publicUrl, machine.getMacAddress());
            } else {
                log.info("Machine {} is {}. Order {} queued.", machine.getMacAddress(), machine.getStatus(), orderId);
            }

            Files.deleteIfExists(pngPath);
            Files.deleteIfExists(svgPath);
            Files.deleteIfExists(gcodePath);
            log.info("Order {} processing complete", orderId);

        } catch (Exception e) {
            log.error("Error processing order {}: {}", orderId, e.getMessage(), e);
            order.setStatus("FAILED_PROCESSING");
            orderRepository.save(order);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  CORE FIX: inject viewBox + tính effective dimensions (fit-within)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Đảm bảo SVG có viewBox hợp lệ, rồi tính effective mm dimensions
     * sao cho gcode KHÔNG BAO GIỜ vượt quá targetW x targetH.
     *
     * Logic fit-within:
     *   scaleX = targetW / svgPixelW
     *   scaleY = targetH / svgPixelH
     *   scale  = min(scaleX, scaleY)   ← chiều bị chật hơn quyết định
     *   effectiveW = svgPixelW * scale  ← ≤ targetW
     *   effectiveH = svgPixelH * scale  ← ≤ targetH
     *
     * svg2gcode nhận width="effectiveW mm" height="effectiveH mm"
     * và map toàn bộ viewBox vào kích thước đó → 1:1 chính xác.
     *
     * @return double[]{effectiveW, effectiveH} tính bằng mm
     */
    private double[] injectViewBoxAndFitWithin(Path svgPath,
                                               double targetW,
                                               double targetH) throws IOException {
        String svg = Files.readString(svgPath);

        // ── 1. Tìm kích thước pixel thực của SVG ────────────────────────────
        double pxW = 0, pxH = 0;

        // Ưu tiên width/height attribute
        Matcher mW = Pattern.compile("<svg[^>]*\\swidth=\"([\\d.]+)\"").matcher(svg);
        Matcher mH = Pattern.compile("<svg[^>]*\\sheight=\"([\\d.]+)\"").matcher(svg);
        if (mW.find()) pxW = Double.parseDouble(mW.group(1));
        if (mH.find()) pxH = Double.parseDouble(mH.group(1));

        // Fallback: đọc từ viewBox (format: "minX minY width height")
        // Hỗ trợ cả số âm ở minX/minY
        if (pxW == 0 || pxH == 0) {
            Matcher mVB = Pattern.compile(
                    "viewBox=\"[-\\d.]+ [-\\d.]+ ([\\d.]+) ([\\d.]+)\""
            ).matcher(svg);
            if (mVB.find()) {
                pxW = Double.parseDouble(mVB.group(1));
                pxH = Double.parseDouble(mVB.group(2));
            }
        }

        // ── 2. Tính effective dimensions (fit-within, không vượt target) ────
        double effectiveW, effectiveH;
        double viewBoxW, viewBoxH;

        if (pxW > 0 && pxH > 0) {
            double scaleX = targetW / pxW;
            double scaleY = targetH / pxH;
            double scale  = Math.min(scaleX, scaleY); // ← key: lấy min

            effectiveW = pxW * scale; // ≤ targetW
            effectiveH = pxH * scale; // ≤ targetH
            viewBoxW   = pxW;         // giữ nguyên px để svg2gcode scale đúng
            viewBoxH   = pxH;

            log.info("SVG fit-within: px={}x{} → target={}x{}mm, scale={}, effective={}x{}mm",
                    pxW, pxH, targetW, targetH,
                    String.format(Locale.US, "%.5f", scale),
                    String.format(Locale.US, "%.3f", effectiveW),
                    String.format(Locale.US, "%.3f", effectiveH));
        } else {
            // Không tìm được px size: dùng target làm viewBox luôn (1 unit = 1 mm)
            effectiveW = targetW;
            effectiveH = targetH;
            viewBoxW   = targetW;
            viewBoxH   = targetH;
            log.warn("Cannot determine SVG pixel size — using target {}x{}mm as viewBox (1:1)",
                    targetW, targetH);
        }

        // ── 3. Rebuild SVG header sạch ───────────────────────────────────────
        // Xóa hết width/height/viewBox cũ
        svg = svg.replaceAll("\\swidth=\"[^\"]*\"",   "");
        svg = svg.replaceAll("\\sheight=\"[^\"]*\"",  "");
        svg = svg.replaceAll("\\sviewBox=\"[^\"]*\"", "");

        // Inject lại: viewBox px + width/height mm
        // svg2gcode dùng width÷viewBox để tính 1px = ? mm
        String newAttrs = String.format(Locale.US,
                " viewBox=\"0 0 %.3f %.3f\" width=\"%.3fmm\" height=\"%.3fmm\"",
                viewBoxW, viewBoxH, effectiveW, effectiveH);

        svg = svg.replaceFirst("<svg", "<svg" + newAttrs);

        Files.writeString(svgPath, svg);
        log.info("SVG header rebuilt: viewBox=0 0 {} {}, width={}mm, height={}mm",
                viewBoxW, viewBoxH,
                String.format(Locale.US, "%.3f", effectiveW),
                String.format(Locale.US, "%.3f", effectiveH));

        return new double[]{ effectiveW, effectiveH };
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  SAFETY NET: validate gcode không vượt target dimension
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Scan toàn bộ G-code, tìm giá trị X/Y lớn nhất.
     * Trừ đi origin (10,10) để ra span thực tế.
     * Throw nếu vượt quá targetW x targetH + 0.5mm tolerance.
     */
    private void assertGcodeWithinBounds(Path gcodePath,
                                         double targetW,
                                         double targetH) throws IOException {
        String content = Files.readString(gcodePath);

        double maxX = Double.MIN_VALUE;
        double maxY = Double.MIN_VALUE;

        Matcher m = Pattern.compile("([XY])(-?[\\d.]+)").matcher(content);
        while (m.find()) {
            double val = Double.parseDouble(m.group(2));
            if ("X".equals(m.group(1))) maxX = Math.max(maxX, val);
            else                         maxY = Math.max(maxY, val);
        }

        if (maxX == Double.MIN_VALUE || maxY == Double.MIN_VALUE) {
            log.warn("Cannot find X/Y coordinates in gcode — skipping bounds check");
            return;
        }

        // --origin 10,10 → span = max - 10
        double spanX = maxX - 10;
        double spanY = maxY - 10;
        double tolerance = 0.5; // mm

        log.info("Gcode bounds: spanX={}mm, spanY={}mm (limit {}x{}mm)",
                String.format(Locale.US, "%.3f", spanX),
                String.format(Locale.US, "%.3f", spanY),
                targetW, targetH);

        if (spanX > targetW + tolerance || spanY > targetH + tolerance) {
            throw new RuntimeException(String.format(
                    "Gcode exceeds dimension limit! spanX=%.3f > %.3f OR spanY=%.3f > %.3f (tolerance %.1fmm)",
                    spanX, targetW, spanY, targetH, tolerance));
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  HELPERS (không đổi)
    // ═══════════════════════════════════════════════════════════════════════

    @Override
    public byte[] downloadFromUrl(String url) throws Exception {
        try (InputStream in = URI.create(url).toURL().openStream()) {
            return in.readAllBytes();
        }
    }

    @Override
    public byte[] convertPngToSvg(Path pngPath, Path svgPath) {
        log.info("Executing vtracer: {} -> {}", pngPath, svgPath);
        String[] vtracerCmd = {
                "vtracer",
                "--input",            pngPath.toString(),
                "--output",           svgPath.toString(),
                "--colormode",        "bw",
                "--preset",           "bw",
                "--mode",             "spline",
                "--filter_speckle",   "10",
                "--corner_threshold", "60",
                "--path_precision",   "3"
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

    private void roundGcodeCoordinates(Path gcodePath) throws IOException {
        String content = Files.readString(gcodePath);
        Pattern pattern = Pattern.compile("(\\d+\\.\\d{4,})");
        Matcher matcher = pattern.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            double value = Double.parseDouble(matcher.group(1));
            matcher.appendReplacement(sb, String.format(Locale.US, "%.3f", value));
        }
        matcher.appendTail(sb);
        Files.writeString(gcodePath, sb.toString());
        log.info("Rounded G-code coordinates: {}", gcodePath.getFileName());
    }

    private void duplicateGcodePasses(Path gcodePath, int passes) throws IOException {
        String content = Files.readString(gcodePath);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < passes; i++) {
            sb.append("; --- PASS ").append(i + 1).append(" ---\n");
            sb.append(content).append("\n");
        }
        Files.writeString(gcodePath, sb.toString());
    }

    private String extractExtension(String url) {
        String path = url.split("[?#]")[0];
        int lastDot = path.lastIndexOf('.');
        if (lastDot < 0 || lastDot == path.length() - 1) return ".png";
        String ext = path.substring(lastDot).toLowerCase();
        return ext.matches("\\.(png|jpg|jpeg|bmp|tiff|webp)") ? ext : ".png";
    }
}