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
    private String basePrompt =
            "Convert this image into clean black line art optimized for laser engraving. " +
                    "White background (#FFFFFF) and pure black lines (#000000) only. " +
                    "Extract the main outlines and important structural details only. " +
                    "Remove all colors, gradients, shading, textures, backgrounds, and photographic details. " +
                    "Lines must be solid, continuous, and clearly separated. " +
                    "Avoid double lines or parallel outlines. " +
                    "Remove small dots, noise, and micro details. " +
                    "Keep line thickness consistent and thick enough for engraving (minimum 0.3mm equivalent). " +
                    "Prefer clean closed shapes and smooth contours. " +
                    "Do NOT add new details and do NOT distort or oversimplify the main shapes. " +
                    "Output: high-contrast pure black and white PNG suitable for vector tracing and laser engraving.";
}
