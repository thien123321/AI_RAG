package com.cloneai.chat;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record ChatRequest(
            @NotBlank String message,
            String sessionId
    ) {
    }

    public record SourceResponse(
            String sourceName,
            String excerpt,
            double score
    ) {
    }

    public record UsageResponse(
            Integer promptTokens,
            Integer completionTokens
    ) {
    }

    public record ChatResponse(
            String answer,
            List<SourceResponse> sources,
            UsageResponse usage,
            String sessionId
    ) {
    }

    public record ChatStreamEvent(
            String type,
            String content,
            List<SourceResponse> sources,
            boolean done
    ) {
    }
}

