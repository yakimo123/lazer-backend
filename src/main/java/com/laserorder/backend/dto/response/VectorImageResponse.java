package com.laserorder.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for vector image processing result.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VectorImageResponse {
    
    private Long imageId;
    private String originalFileName;
    private String processedFilePath;
    private String publicUrl;
    private String imageType;
    private Long userId;
    private String aiDescription;
    private LocalDateTime createdAt;
}
