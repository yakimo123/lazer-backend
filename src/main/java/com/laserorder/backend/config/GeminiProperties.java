package com.laserorder.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "gemini.api")
@Getter
@Setter
public class GeminiProperties {
    
    private String key;
    private String baseUrl;
    private String model;
    private int timeout = 60000;
    
    /**
     * Base prompt appended to all image generation requests.
     * Ensures consistent vector line art style output.
     */
    private String basePrompt = "Convert this image to black line art for laser engraving. " +
            "White background (#FFFFFF), black lines (#000000) only. " +
            "Extract main outlines and important structural details. " +
            "Remove all: colors, gradients, shading, textures, backgrounds. " +
            "Keep lines thick enough to engrave (minimum 0.3mm equivalent). " +
            "Do NOT add new details. Do NOT over-simplify main shapes. " +
            "Output: pure B&W PNG, laser engraving ready.";
}
