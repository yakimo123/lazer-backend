package com.laserorder.backend.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request DTO for Gemini API multimodal image generation.
 * Structure follows Gemini API specification for generateContent endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeminiRequest {
    
    private List<Content> contents;
    private GenerationConfig generationConfig;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Content {
        private List<Part> parts;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Part {
        private String text;
        private InlineData inlineData;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InlineData {
        private String mimeType;
        private String data; // Base64 encoded image
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerationConfig {
        private List<String> responseModalities;
    }
    
    /**
     * Factory method to create a request for image generation.
     */
    public static GeminiRequest forImageGeneration(String base64Image, String mimeType, String prompt) {
        return GeminiRequest.builder()
            .contents(List.of(
                Content.builder()
                    .parts(List.of(
                        Part.builder()
                            .text(prompt)
                            .build(),
                        Part.builder()
                            .inlineData(InlineData.builder()
                                .mimeType(mimeType)
                                .data(base64Image)
                                .build())
                            .build()
                    ))
                    .build()
            ))
            .generationConfig(GenerationConfig.builder()
                .responseModalities(List.of("TEXT", "IMAGE"))
                .build())
            .build();
    }
    
    /**
     * Factory method for text-only prompt with image output.
     */
    public static GeminiRequest forTextToImage(String prompt) {
        return GeminiRequest.builder()
            .contents(List.of(
                Content.builder()
                    .parts(List.of(
                        Part.builder()
                            .text(prompt)
                            .build()
                    ))
                    .build()
            ))
            .generationConfig(GenerationConfig.builder()
                .responseModalities(List.of("TEXT", "IMAGE"))
                .build())
            .build();
    }
}
