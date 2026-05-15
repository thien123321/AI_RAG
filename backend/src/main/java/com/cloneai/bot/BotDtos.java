package com.cloneai.bot;

import com.cloneai.common.domain.BotStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class BotDtos {

    private BotDtos() {
    }

    public record CreateBotRequest(
            @NotBlank @Size(max = 255) String name,
            @NotBlank String systemPrompt,
            @NotBlank String welcomeMessage,
            @NotBlank String modelName,
            @NotNull @Min(0) @Max(2) Double temperature,
            @NotNull @Min(1) @Max(100) Integer topK,
            @NotNull @Min(0) @Max(1) Double topP,
            @NotNull @Min(1) @Max(20) Integer retrievalTopK
    ) {
    }

    public record UpdateBotRequest(
            @NotBlank @Size(max = 255) String name,
            @NotBlank String systemPrompt,
            @NotBlank String welcomeMessage,
            @NotBlank String modelName,
            @NotNull @Min(0) @Max(2) Double temperature,
            @NotNull @Min(1) @Max(100) Integer topK,
            @NotNull @Min(0) @Max(1) Double topP,
            @NotNull @Min(1) @Max(20) Integer retrievalTopK,
            @NotNull BotStatus status
    ) {
    }

    public record BotResponse(
            java.util.UUID id,
            String name,
            String slug,
            String systemPrompt,
            String welcomeMessage,
            String modelName,
            double temperature,
            int topK,
            double topP,
            int retrievalTopK,
            BotStatus status,
            java.time.OffsetDateTime createdAt,
            java.time.OffsetDateTime updatedAt
    ) {
    }
}

