package com.laserorder.backend.service;

import com.laserorder.backend.dto.response.VectorImageResponse;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Mono;

/**
 * Service interface for vector image processing using AI.
 */
public interface VectorImageService {
    
    /**
     * Process an image with AI and save the result.
     *
     * @param file   the image file to process
     * @param userId the user who owns this image
     * @param prompt optional prompt describing how to process the image
     * @return Mono containing the processed image response
     */
    Mono<VectorImageResponse> processImage(MultipartFile file, Long userId, String prompt);
}
