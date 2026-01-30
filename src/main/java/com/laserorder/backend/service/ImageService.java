package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.response.ImageResponse;

import java.util.List;

public interface ImageService {
    ImageResponse createImage(CreateImageRequest request);
    List<ImageResponse> getImagesByUserId(Long userId);
}
