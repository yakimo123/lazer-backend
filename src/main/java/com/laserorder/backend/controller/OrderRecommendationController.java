package com.laserorder.backend.controller;

import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.SvgAnalysisGeminiResponse;
import com.laserorder.backend.service.OrderRecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
@Slf4j
public class OrderRecommendationController {

    private final OrderRecommendationService orderRecommendationService;

    /**
     * Retrieves AI-based recommendations for image engraving size and print pricing selection.
     * The response contains a detailed JSON evaluating all available presets
     * against auto-scaling logic rules:
     * - fillRatioPercent: Economy scoring on wasted print space
     * - effectiveSize: Predicted engraving size after bounding box scale
     * - riskAreas: Detail warnings about potential burn marks or detail loss
     * - recommendation.primary: The final AI-decided optimal size and pricing preset
     */
    @PostMapping("/size")
    public ApiResponse<SvgAnalysisGeminiResponse> getRecommendation(
            @RequestParam("pngUrl") String pngUrl,
            @RequestParam(value = "materialId", required = false) Long materialId,
            @RequestParam(value = "machineId", required = false) Long machineId) {

        log.info("Received request for size recommendation from URL: {}", pngUrl);

        try {
            SvgAnalysisGeminiResponse response = 
                orderRecommendationService.getRecommendation(pngUrl, materialId, machineId);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("Recommendation error: {}", e.getMessage());
            return ApiResponse.error(500, "Failed to get recommendation: " + e.getMessage());
        }
    }
}
