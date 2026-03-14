package com.laserorder.backend.service;

import com.laserorder.backend.dto.response.GeminiResponse;
import reactor.core.publisher.Mono;

/**
 * Service interface for interacting with Google Gemini AI API.
 */
public interface GeminiService {
    
    /**
     * Process an image with AI and generate a new image based on the prompt.
     *
     * @param imageData byte array of the input image
     * @param mimeType  MIME type of the image (e.g., "image/png", "image/jpeg")
     * @param prompt    text prompt describing what to do with the image
     * @return Mono containing the Gemini response with generated image
     */
    Mono<GeminiResponse> processImage(byte[] imageData, String mimeType, String prompt);
    
    /**
     * Generate an image from a text prompt only.
     *
     * @param prompt text prompt describing the image to generate
     * @return Mono containing the Gemini response with generated image
     */
    Mono<GeminiResponse> generateImage(String prompt);

    /**
     * Phân tích SVG và gợi ý kích thước phù hợp nhất dựa trên PNG preview và kết quả đo đạc.
     */
    Mono<com.laserorder.backend.dto.response.SvgAnalysisGeminiResponse> recommend(
        byte[] cleanedPngBytes,
        com.laserorder.backend.dto.response.SvgAnalysisResponse metrics,
        java.util.List<com.laserorder.backend.entity.PrintPricing> availableSizes,
        com.laserorder.backend.dto.request.SvgAnalysisGeminiRequest.CustomSizePolicy policy
    );

    record SizeDimension(double widthMm, double heightMm) {
        public static SizeDimension parse(String size) {
            // "100x60" → width=100, height=60
            String[] parts = size.toLowerCase().split("x");
            return new SizeDimension(
                Double.parseDouble(parts[0].trim()),
                Double.parseDouble(parts[1].trim())
            );
        }
        public double ratio() { return widthMm / heightMm; }
    }
}
