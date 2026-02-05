package com.laserorder.backend.controller;

import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.VectorImageResponse;
import com.laserorder.backend.service.VectorImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controller for vector image processing using Gemini AI.
 */
@RestController
@RequestMapping("/api/v1/vector-images")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Vector Image", description = "AI-powered image processing endpoints")
public class VectorImageController {

    private final VectorImageService vectorImageService;

    @PostMapping(value = "/process", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Process image with AI",
        description = "Uploads an image, processes it with Gemini AI based on the prompt, saves the result, and returns the URL"
    )
    public ApiResponse<VectorImageResponse> processImage(
            @Parameter(description = "Image file to process (jpg, png, gif, webp - max 10MB)")
            @RequestParam("file") MultipartFile file,
            
            @Parameter(description = "User ID who owns this image")
            @RequestParam("userId") Long userId,
            
            @Parameter(description = "Prompt describing how to process the image")
            @RequestParam(value = "prompt", required = false) String prompt
    ) {
        log.info("Processing image for user: {}", userId);
        VectorImageResponse response = vectorImageService.processImage(file, userId, prompt).block();
        return ApiResponse.success("Image processed successfully", response);
    }
}
