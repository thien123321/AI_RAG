package com.cloneai.apikey;

import com.cloneai.common.domain.ApiKeyStatus;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class ApiKeyDtos {

    private ApiKeyDtos() {
    }

    public record CreateApiKeyRequest(
            @NotBlank String name,
            @NotNull @Min(1) @Max(5000) Integer rateLimitPerMinute,
            @Future java.time.OffsetDateTime expiresAt
    ) {
    }

    public record ApiKeyResponse(
            java.util.UUID id,
            String name,
            String keyPrefix,
            ApiKeyStatus status,
            int rateLimitPerMinute,
            java.time.OffsetDateTime lastUsedAt,
            java.time.OffsetDateTime expiresAt,
            java.time.OffsetDateTime createdAt
    ) {
    }

    public record CreateApiKeyResponse(
            java.util.UUID id,
            String name,
            String keyPrefix,
            String plaintextKey,
            int rateLimitPerMinute,
            java.time.OffsetDateTime expiresAt
    ) {
    }
}

