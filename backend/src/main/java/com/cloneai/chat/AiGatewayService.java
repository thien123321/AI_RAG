package com.cloneai.chat;

import com.cloneai.common.config.AppProperties;
import com.cloneai.common.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

@Service
public class AiGatewayService {

    private final WebClient webClient;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public AiGatewayService(@Qualifier("aiWebClient") WebClient aiWebClient, AppProperties properties, ObjectMapper objectMapper) {
        this.webClient = aiWebClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public ChatResult generateAnswer(String requestedModel, String prompt, double temperature, double topP) {
        requireApiKey();
        JsonNode root = post(
                "/chat/completions",
                Map.of(
                        "model", resolveChatModel(requestedModel),
                        "messages", List.of(Map.of("role", "user", "content", prompt)),
                        "temperature", temperature,
                        "top_p", topP,
                        "max_tokens", properties.ai().maxOutputTokens()
                ),
                "NVIDIA chat request failed"
        );

        String answer = root.path("choices").path(0).path("message").path("content").asText("").trim();
        if (answer.isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "NVIDIA chat returned an empty response");
        }

        JsonNode usage = root.path("usage");
        return new ChatResult(
                answer,
                usage.path("prompt_tokens").isMissingNode() ? null : usage.path("prompt_tokens").asInt(),
                usage.path("completion_tokens").isMissingNode() ? null : usage.path("completion_tokens").asInt()
        );
    }

    public float[] embedDocument(String text) {
        return embed(text, "passage");
    }

    public float[] embedQuery(String text) {
        return embed(text, "query");
    }

    private float[] embed(String text, String inputType) {
        requireApiKey();
        JsonNode root = post(
                "/embeddings",
                Map.of(
                        "model", properties.ai().embeddingModel(),
                        "input", text,
                        "input_type", inputType,
                        "encoding_format", "float"
                ),
                "NVIDIA embedding request failed"
        );

        JsonNode embeddingNode = root.path("data").path(0).path("embedding");
        if (!embeddingNode.isArray() || embeddingNode.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "NVIDIA embedding returned an empty vector");
        }

        float[] vector = new float[embeddingNode.size()];
        for (int i = 0; i < embeddingNode.size(); i++) {
            vector[i] = (float) embeddingNode.get(i).asDouble();
        }
        return vector;
    }

    private JsonNode post(String path, Object payload, String fallbackMessage) {
        String response;
        try {
            response = webClient.post()
                    .uri(path)
                    .bodyValue(payload)
                    .exchangeToMono(clientResponse -> clientResponse.bodyToMono(String.class).defaultIfEmpty("")
                            .map(body -> {
                                if (!clientResponse.statusCode().is2xxSuccessful()) {
                                    throw new ApiException(mapStatus(clientResponse.statusCode().value()), extractErrorMessage(body, fallbackMessage));
                                }
                                return body;
                            }))
                    .block(Duration.ofSeconds(properties.ai().timeoutSeconds()));
        } catch (RuntimeException exception) {
            if (isTimeout(exception)) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, fallbackMessage + " timed out after " + properties.ai().timeoutSeconds() + "s");
            }
            throw exception;
        }

        if (response == null || response.isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, fallbackMessage);
        }

        try {
            return objectMapper.readTree(response);
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, fallbackMessage);
        }
    }

    private HttpStatus mapStatus(int statusCode) {
        if (statusCode == 401 || statusCode == 403) {
            return HttpStatus.BAD_GATEWAY;
        }
        if (statusCode == 429) {
            return HttpStatus.TOO_MANY_REQUESTS;
        }
        return HttpStatus.BAD_GATEWAY;
    }

    private boolean isTimeout(RuntimeException exception) {
        return exception.getCause() instanceof TimeoutException
                || (exception.getMessage() != null && exception.getMessage().contains("Timeout on blocking read"));
    }

    private String extractErrorMessage(String body, String fallbackMessage) {
        try {
            JsonNode root = objectMapper.readTree(body);
            String message = root.path("error").path("message").asText("").trim();
            if (!message.isBlank()) {
                return "NVIDIA AI: " + message;
            }
        } catch (Exception ignored) {
        }

        if (body != null && !body.isBlank()) {
            return "NVIDIA AI: " + body;
        }
        return fallbackMessage;
    }

    private String resolveChatModel(String requestedModel) {
        if (requestedModel != null && requestedModel.startsWith("nvidia/")) {
            return requestedModel;
        }
        return properties.ai().chatModel();
    }

    private void requireApiKey() {
        if (properties.ai().apiKey() == null || properties.ai().apiKey().isBlank()) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "NVIDIA_API_KEY is not configured");
        }
    }

    public record ChatResult(String answer, Integer promptTokens, Integer completionTokens) {
    }
}
