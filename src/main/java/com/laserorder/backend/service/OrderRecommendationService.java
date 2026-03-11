package com.laserorder.backend.service;

import com.laserorder.backend.dto.response.SvgAnalysisGeminiResponse;
import reactor.core.publisher.Mono;

public interface OrderRecommendationService {
    /**
     * Thu thập dữ liệu và gọi Gemini để gợi ý kích thước khắc laser.
     *
     * @param pngUrl          URL của file PNG preview
     * @param materialId      ID vật liệu (optional)
     * @param machineId       ID máy laser (optional)
     * @return Gợi ý kích thước từ Gemini
     */
    Mono<SvgAnalysisGeminiResponse> getRecommendation(
        String pngUrl,
        Long materialId,
        Long machineId
    );
}
