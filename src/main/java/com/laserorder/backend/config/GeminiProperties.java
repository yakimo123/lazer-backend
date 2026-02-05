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
    private String basePrompt = "Minimalist black and white line art. " +
        "Vector style, white background, no shading, no gradients, " +
        "no gray scales, thin black outlines only, coloring book style, less detail.";
}
