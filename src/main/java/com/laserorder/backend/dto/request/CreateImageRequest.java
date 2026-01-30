package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateImageRequest {
    @NotNull
    private Long userId;

    @NotBlank
    private String filePath;

    private String imageType;
    
    // Optional: categoryIds if we support tagging immediately
}
