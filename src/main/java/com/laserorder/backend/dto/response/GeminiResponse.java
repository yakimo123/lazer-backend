package com.laserorder.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Optional;

/**
 * Response DTO for Gemini API generateContent endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeminiResponse {
    
    private List<Candidate> candidates;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Candidate {
        private Content content;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Content {
        private List<Part> parts;
        private String role;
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
    
    /**
     * Extract the first image data from response.
     * 
     * @return Optional containing Base64 image data and mimeType
     */
    public Optional<ImageData> extractImage() {
        if (candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        
        return candidates.stream()
            .filter(c -> c.getContent() != null && c.getContent().getParts() != null)
            .flatMap(c -> c.getContent().getParts().stream())
            .filter(p -> p.getInlineData() != null && p.getInlineData().getData() != null)
            .findFirst()
            .map(p -> new ImageData(
                p.getInlineData().getData(),
                p.getInlineData().getMimeType()
            ));
    }
    
    /**
     * Extract text response from Gemini.
     */
    public Optional<String> extractText() {
        if (candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        
        return candidates.stream()
            .filter(c -> c.getContent() != null && c.getContent().getParts() != null)
            .flatMap(c -> c.getContent().getParts().stream())
            .filter(p -> p.getText() != null && !p.getText().isBlank())
            .map(Part::getText)
            .findFirst();
    }
    
    @Data
    @AllArgsConstructor
    public static class ImageData {
        private String base64Data;
        private String mimeType;
        
        public byte[] toByteArray() {
            return java.util.Base64.getDecoder().decode(base64Data);
        }
    }
}
