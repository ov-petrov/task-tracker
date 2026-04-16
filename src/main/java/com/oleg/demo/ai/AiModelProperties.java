package com.oleg.demo.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai.model")
public record AiModelProperties(
        String url,
        String name,
        String apiKey
) {
    public boolean configured() {
        return url != null && !url.isBlank()
                && name != null && !name.isBlank()
                && apiKey != null && !apiKey.isBlank();
    }
}
