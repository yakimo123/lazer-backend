package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.response.ImageResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ImageService {
    ImageResponse createImage(CreateImageRequest request);
    
    ImageResponse uploadImage(MultipartFile file, Long userId, String imageType);
    
    List<ImageResponse> getImagesByUserId(Long userId);
    
    /**
     * Save an AI-processed image from byte array.
     *
     * @param imageData image bytes from AI processing
     * @param userId    user who owns the image
     * @param fileName  original or generated file name
     * @param imageType type of image (e.g., "ai_processed")
     * @return ImageResponse with saved image details
     */
    ImageResponse saveProcessedImage(byte[] imageData, Long userId, String fileName, String imageType);
}
