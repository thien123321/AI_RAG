package com.cloneai.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        String corsOrigins,
        String uploadRoot,
        String baseUrl,
        Qdrant qdrant,
        Ai ai,
        Ingestion ingestion,
        Ocr ocr
) {
    public record Jwt(String secret, int accessTokenMinutes, int refreshTokenDays) {}
    public record Qdrant(String url, String collectionName, int vectorSize, int timeoutSeconds) {}
    public record Ai(String baseUrl, String apiKey, String chatModel, String embeddingModel, int maxOutputTokens, int timeoutSeconds) {}
    public record Ingestion(int chunkSize, int chunkOverlap, int executorCoreSize, int executorMaxSize, int executorQueueCapacity) {}
    public record Ocr(boolean enabled, String languages, int dpi, int timeoutSeconds) {}
}
