package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.ImageResponse;
import com.laserorder.backend.service.ImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/images")
@RequiredArgsConstructor
@Tag(name = "Image", description = "Image management endpoints")
public class ImageController {

    private final ImageService imageService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create image metadata", description = "Creates image record with provided file path (no actual file upload)")
    public ApiResponse<ImageResponse> create(@Valid @RequestBody CreateImageRequest request) {
        return ApiResponse.success(imageService.createImage(request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload image file", description = "Uploads image file to Cloudflare R2 storage and creates database record")
    public ApiResponse<ImageResponse> upload(
            @Parameter(description = "Image file to upload (jpg, png, gif, webp - max 10MB)")
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "User ID who owns this image")
            @RequestParam("userId") Long userId,
            @Parameter(description = "Type of image (e.g., 'original', 'processed')")
            @RequestParam(value = "imageType", required = false) String imageType
    ) {
        return ApiResponse.success(imageService.uploadImage(file, userId, imageType));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get images by user", description = "Returns all images owned by a specific user")
    public ApiResponse<List<ImageResponse>> getByUser(@PathVariable Long userId) {
        return ApiResponse.success(imageService.getImagesByUserId(userId));
    }
}
