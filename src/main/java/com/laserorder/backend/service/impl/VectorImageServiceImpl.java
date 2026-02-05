package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.response.GeminiResponse;
import com.laserorder.backend.dto.response.ImageResponse;
import com.laserorder.backend.dto.response.VectorImageResponse;
import com.laserorder.backend.exception.FileStorageException;
import com.laserorder.backend.exception.GeminiProcessingException;
import com.laserorder.backend.service.GeminiService;
import com.laserorder.backend.service.ImageService;
import com.laserorder.backend.service.VectorImageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Implementation of VectorImageService for AI-powered image processing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
class VectorImageServiceImpl implements VectorImageService {

    private final GeminiService geminiService;
    private final ImageService imageService;

    private static final String DEFAULT_PROMPT = "Transform this image into a vector-style illustration while preserving all details.";

    @Override
    public Mono<VectorImageResponse> processImage(MultipartFile file, Long userId, String prompt) {
        log.info("Processing image for user: {}, prompt: {}", userId, prompt);

        // Validate file
        if (file == null || file.isEmpty()) {
            return Mono.error(new FileStorageException("File is empty or null"));
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Mono.error(new FileStorageException("Invalid file type. Only images are allowed."));
        }

        String effectivePrompt = (prompt != null && !prompt.isBlank()) ? prompt : DEFAULT_PROMPT;
        String originalFileName = file.getOriginalFilename();

        try {
            byte[] imageBytes = file.getBytes();

            return geminiService.processImage(imageBytes, contentType, effectivePrompt)
                .flatMap(geminiResponse -> processGeminiResponse(geminiResponse, userId, originalFileName))
                .doOnSuccess(response -> log.info("Image processed successfully for user: {}", userId))
                .doOnError(error -> log.error("Failed to process image: {}", error.getMessage()));

        } catch (IOException e) {
            log.error("Failed to read uploaded file: {}", e.getMessage());
            return Mono.error(new FileStorageException("Failed to read uploaded file", e));
        }
    }

    private Mono<VectorImageResponse> processGeminiResponse(
            GeminiResponse geminiResponse, 
            Long userId, 
            String originalFileName
    ) {
        // Extract image from response
        GeminiResponse.ImageData imageData = geminiResponse.extractImage()
            .orElseThrow(() -> new GeminiProcessingException("Gemini did not return an image"));

        // Generate unique file name
        String extension = getExtensionFromMimeType(imageData.getMimeType());
        String generatedFileName = "ai_" + UUID.randomUUID() + extension;

        // Save processed image
        ImageResponse savedImage = imageService.saveProcessedImage(
            imageData.toByteArray(),
            userId,
            generatedFileName,
            "ai_processed"
        );

        // Extract text description if available
        String aiDescription = geminiResponse.extractText().orElse(null);

        // Build response
        VectorImageResponse response = VectorImageResponse.builder()
            .imageId(savedImage.getId())
            .originalFileName(originalFileName)
            .processedFilePath(savedImage.getFilePath())
            .publicUrl(savedImage.getFilePath())
            .imageType("ai_processed")
            .userId(userId)
            .aiDescription(aiDescription)
            .createdAt(LocalDateTime.now())
            .build();

        return Mono.just(response);
    }

    private String getExtensionFromMimeType(String mimeType) {
        if (mimeType == null) return ".png";
        return switch (mimeType.toLowerCase()) {
            case "image/jpeg" -> ".jpg";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> ".png";
        };
    }
}
