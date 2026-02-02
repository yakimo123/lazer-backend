package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.response.ImageResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ImageService {
    ImageResponse createImage(CreateImageRequest request);
    
    ImageResponse uploadImage(MultipartFile file, Long userId, String imageType);
    
    List<ImageResponse> getImagesByUserId(Long userId);
}
