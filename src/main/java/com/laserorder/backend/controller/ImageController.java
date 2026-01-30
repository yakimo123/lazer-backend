package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.response.ApiResponse;
import com.laserorder.backend.dto.response.ImageResponse;
import com.laserorder.backend.service.ImageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ImageResponse> create(@Valid @RequestBody CreateImageRequest request) {
        return ApiResponse.success(imageService.createImage(request));
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<List<ImageResponse>> getByUser(@PathVariable Long userId) {
        return ApiResponse.success(imageService.getImagesByUserId(userId));
    }
}
