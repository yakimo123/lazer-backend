package com.laserorder.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient geminiWebClient(GeminiProperties geminiProperties) {
        HttpClient httpClient = HttpClient.create()
            .responseTimeout(Duration.ofMillis(geminiProperties.getTimeout()));

        return WebClient.builder()
            .baseUrl(geminiProperties.getBaseUrl())
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            .codecs(configurer -> configurer
                .defaultCodecs()
                .maxInMemorySize(50 * 1024 * 1024)) // 50MB for large image responses
            .build();
    }
}
