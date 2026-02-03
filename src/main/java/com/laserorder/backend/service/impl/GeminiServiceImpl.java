package com.laserorder.backend.service.impl;

import com.laserorder.backend.config.GeminiProperties;
import com.laserorder.backend.dto.request.GeminiRequest;
import com.laserorder.backend.dto.response.GeminiResponse;
import com.laserorder.backend.service.GeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Base64;

/**
 * Implementation of GeminiService using WebClient to call Gemini REST API.
 */
@Service
@RequiredArgsConstructor
@Slf4j
class GeminiServiceImpl implements GeminiService {

    private final WebClient geminiWebClient;
    private final GeminiProperties geminiProperties;

    @Override
    public Mono<GeminiResponse> processImage(byte[] imageData, String mimeType, String prompt) {
        log.info("Processing image with Gemini AI. MimeType: {}, Prompt: {}", mimeType, prompt);
        
        String base64Image = Base64.getEncoder().encodeToString(imageData);
        String fullPrompt = buildFullPrompt(prompt);
        GeminiRequest request = GeminiRequest.forImageGeneration(base64Image, mimeType, fullPrompt);
        
        return callGeminiApi(request);
    }

    @Override
    public Mono<GeminiResponse> generateImage(String prompt) {
        log.info("Generating image from text prompt: {}", prompt);
        
        String fullPrompt = buildFullPrompt(prompt);
        GeminiRequest request = GeminiRequest.forTextToImage(fullPrompt);
        
        return callGeminiApi(request);
    }

    /**
     * Builds the full prompt by combining user prompt with base prompt for consistent style.
     */
    private String buildFullPrompt(String userPrompt) {
        String basePrompt = geminiProperties.getBasePrompt();
        if (userPrompt == null || userPrompt.isBlank()) {
            return basePrompt;
        }
        return userPrompt + ". " + basePrompt;
    }

    private Mono<GeminiResponse> callGeminiApi(GeminiRequest request) {
        String endpoint = String.format("/models/%s:generateContent?key=%s",
            geminiProperties.getModel(),
            geminiProperties.getKey());

        return geminiWebClient
            .post()
            .uri(endpoint)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .retrieve()
            .bodyToMono(GeminiResponse.class)
            .doOnSuccess(response -> {
                if (response.extractImage().isPresent()) {
                    log.info("Gemini API returned an image successfully");
                } else {
                    log.warn("Gemini API response did not contain an image");
                }
            })
            .doOnError(error -> {
                if (error instanceof WebClientResponseException wcre) {
                    log.error("Gemini API error: {} - {}", wcre.getStatusCode(), wcre.getResponseBodyAsString());
                } else {
                    log.error("Error calling Gemini API: {}", error.getMessage());
                }
            });
    }
}
