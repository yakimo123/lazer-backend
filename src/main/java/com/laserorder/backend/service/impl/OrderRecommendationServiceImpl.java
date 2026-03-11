package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.SvgAnalysisGeminiRequest.CustomSizePolicy;
import com.laserorder.backend.dto.response.SvgAnalysisGeminiResponse;
import com.laserorder.backend.dto.response.SvgAnalysisResponse;
import com.laserorder.backend.entity.PrintPricing;
import com.laserorder.backend.repository.PrintPricingRepository;
import com.laserorder.backend.service.AsyncOrderProcessingService;
import com.laserorder.backend.service.GeminiService;
import com.laserorder.backend.service.OrderRecommendationService;
import com.laserorder.backend.service.SvgAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderRecommendationServiceImpl implements OrderRecommendationService {

    private final GeminiService geminiService;
    private final SvgAnalysisService svgAnalysisService;
    private final PrintPricingRepository printPricingRepository;
    private final AsyncOrderProcessingService asyncOrderProcessingService;

    @Override
    public Mono<SvgAnalysisGeminiResponse> getRecommendation(
            String pngUrl,
            Long materialId,
            Long machineId) {

        log.info("Collecting data for SVG recommendation from URL (Reactive). pngUrl={}, materialId={}, machineId={}", 
                pngUrl, materialId, machineId);

        return Mono.fromCallable(() -> {
            // 1. Tải PNG và chuyển đổi sang SVG (Blocking I/O wrapped in Callable)
            byte[] pngBytes = asyncOrderProcessingService.downloadFromUrl(pngUrl);
            
            String tempPrefix = UUID.randomUUID().toString();
            Path tempPng = Files.createTempFile("rec_in_" + tempPrefix, ".png");
            Path tempSvg = Files.createTempFile("rec_out_" + tempPrefix, ".svg");
            
            try {
                Files.write(tempPng, pngBytes);
                byte[] svgContent = asyncOrderProcessingService.convertPngToSvg(tempPng, tempSvg);
                
                if (svgContent == null) {
                    throw new RuntimeException("Failed to convert image to SVG for recommendation");
                }
                
                return new ProcessingResult(pngBytes, svgContent);
            } finally {
                Files.deleteIfExists(tempPng);
                Files.deleteIfExists(tempSvg);
            }
        })
        .subscribeOn(Schedulers.boundedElastic()) // Run on boundedElastic for blocking I/O
        .flatMap(result -> {
            // 2. Phân tích SVG lấy metrics kỹ thuật
            SvgAnalysisResponse metrics = svgAnalysisService.analyzeSvg(result.svgContent);

            // 3. Lấy danh sách giá (PrintPricing) dựa trên vật liệu và máy
            List<PrintPricing> availableSizes;
            if (materialId != null && machineId != null) {
                availableSizes = printPricingRepository.findByMaterialIdAndLaserMachineId(materialId, machineId);
            } else if (materialId != null) {
                availableSizes = printPricingRepository.findByMaterialId(materialId);
            } else {
                availableSizes = printPricingRepository.findAll();
            }

            // 4. Khởi tạo chính sách Custom Size
            CustomSizePolicy policy = CustomSizePolicy.builder()
                .allowed(true)
                .minWidthMm(50.0)
                .maxWidthMm(300.0)
                .minHeightMm(50.0)
                .maxHeightMm(300.0)
                .stepMm(5.0)
                .pricePerCm2(new BigDecimal("15000"))
                .note("Kích thước làm tròn đến 5mm")
                .build();

            // 5. Gọi Gemini để kết hợp ảnh và metrics đưa ra gợi ý
            return geminiService.recommend(result.pngBytes, metrics, availableSizes, policy);
        });
    }

    private record ProcessingResult(byte[] pngBytes, byte[] svgContent) {}
}
