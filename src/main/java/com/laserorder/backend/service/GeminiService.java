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
}
