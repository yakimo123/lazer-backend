package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter @Setter @Builder
public class ImageResponse {
    private Long id;
    private Long userId;
    private String filePath;
    private String imageType;
    private LocalDateTime createdAt;
}
