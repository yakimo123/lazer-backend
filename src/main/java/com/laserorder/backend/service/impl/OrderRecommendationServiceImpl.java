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
    public SvgAnalysisGeminiResponse getRecommendation(
            String pngUrl,
            Long materialId,
            Long machineId) {

        log.info("Collecting data for SVG recommendation from URL. pngUrl={}, materialId={}, machineId={}", 
                pngUrl, materialId, machineId);

        // 1. Tải PNG và chuyển đổi sang SVG (Blocking I/O)
        String tempPrefix = UUID.randomUUID().toString();
        Path tempPng = null;
        Path tempSvg = null;
        byte[] svgContent = null;
        byte[] pngBytes = null;
        
        try {
            pngBytes = asyncOrderProcessingService.downloadFromUrl(pngUrl);
            tempPng = Files.createTempFile("rec_in_" + tempPrefix, ".png");
            tempSvg = Files.createTempFile("rec_out_" + tempPrefix, ".svg");
            
            Files.write(tempPng, pngBytes);
            svgContent = asyncOrderProcessingService.convertPngToSvg(tempPng, tempSvg);
            
            if (svgContent == null) {
                throw new RuntimeException("Failed to convert image to SVG for recommendation");
            }
        } catch (Exception e) {
            throw new RuntimeException("Lỗi IO khi xử lý file ảnh: " + e.getMessage(), e);
        } finally {
            if (tempPng != null) {
                try { Files.deleteIfExists(tempPng); } catch (Exception ignored) {}
            }
            if (tempSvg != null) {
                try { Files.deleteIfExists(tempSvg); } catch (Exception ignored) {}
            }
        }

        // 2. Phân tích SVG lấy metrics kỹ thuật
        SvgAnalysisResponse metrics = svgAnalysisService.analyzeSvg(svgContent);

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

        // 5. Gọi Gemini để kết hợp ảnh và metrics đưa ra gợi ý (Block the Mono)
        return geminiService.recommend(pngBytes, metrics, availableSizes, policy).block();
    }
}
