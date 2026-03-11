package com.laserorder.backend.controller;

import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.SvgAnalysisGeminiResponse;
import com.laserorder.backend.service.OrderRecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
@Slf4j
public class OrderRecommendationController {

    private final OrderRecommendationService orderRecommendationService;

    @PostMapping("/size")
    public Mono<ApiResponse<SvgAnalysisGeminiResponse>> getRecommendation(
            @RequestParam("pngUrl") String pngUrl,
            @RequestParam(value = "materialId", required = false) Long materialId,
            @RequestParam(value = "machineId", required = false) Long machineId) {

        log.info("Received request for size recommendation from URL: {}", pngUrl);

        return orderRecommendationService.getRecommendation(pngUrl, materialId, machineId)
                .map(ApiResponse::success)
                .onErrorResume(e -> {
                    log.error("Recommendation error: {}", e.getMessage());
                    return Mono.just(ApiResponse.error(500, "Failed to get recommendation: " + e.getMessage()));
                });
    }
}
