package com.cloneai.knowledge;

import com.cloneai.common.config.AppProperties;
import com.cloneai.chat.AiGatewayService;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

@Service
public class QdrantService {

    private final WebClient webClient;
    private final AppProperties properties;
    private final AiGatewayService aiGatewayService;

    public QdrantService(@Qualifier("qdrantWebClient") WebClient qdrantWebClient, AppProperties properties, AiGatewayService aiGatewayService) {
        this.webClient = qdrantWebClient;
        this.properties = properties;
        this.aiGatewayService = aiGatewayService;
    }

    @PostConstruct
    public void ensureCollection() {
        Map<String, Object> payload = Map.of(
                "vectors", Map.of(
                        "size", properties.qdrant().vectorSize(),
                        "distance", "Cosine"
                )
        );
        webClient.put()
                .uri("/collections/{name}", properties.qdrant().collectionName())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .toBodilessEntity()
                .onErrorResume(ignored -> webClient.get().uri("/collections/{name}", properties.qdrant().collectionName()).retrieve().toBodilessEntity())
                .block(Duration.ofSeconds(properties.qdrant().timeoutSeconds()));
    }

    public void upsert(UUID botId, UUID userId, UUID knowledgeBaseId, String sourceName, List<String> chunks) {
        List<Map<String, Object>> points = new java.util.ArrayList<>();
        int index = 0;
        for (String chunk : chunks) {
            float[] vector = aiGatewayService.embedDocument(chunk);
            points.add(Map.of(
                    "id", UUID.randomUUID().toString(),
                    "vector", vector,
                    "payload", Map.of(
                            "bot_id", botId.toString(),
                            "user_id", userId.toString(),
                            "knowledge_base_id", knowledgeBaseId.toString(),
                            "chunk_index", index++,
                            "source_name", sourceName,
                            "text", chunk
                    )
            ));
        }

        runWithTimeout(() -> webClient.put()
                .uri("/collections/{name}/points?wait=true", properties.qdrant().collectionName())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("points", points))
                .retrieve()
                .toBodilessEntity()
                .block(Duration.ofSeconds(properties.qdrant().timeoutSeconds())), "Qdrant upsert");
    }

    public List<RetrievedChunk> search(UUID botId, String query, int limit) {
        float[] vector = aiGatewayService.embedQuery(query);
        SearchResponse response = runWithTimeout(() -> webClient.post()
                .uri("/collections/{name}/points/search", properties.qdrant().collectionName())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "vector", vector,
                        "limit", limit,
                        "with_payload", true,
                        "filter", Map.of(
                                "must", List.of(Map.of("key", "bot_id", "match", Map.of("value", botId.toString())))
                        )
                ))
                .retrieve()
                .bodyToMono(SearchResponse.class)
                .block(Duration.ofSeconds(properties.qdrant().timeoutSeconds())), "Qdrant search");

        if (response == null || response.result == null) {
            return List.of();
        }

        return response.result.stream()
                .map(item -> new RetrievedChunk(
                        String.valueOf(item.payload.getOrDefault("source_name", "Unknown")),
                        String.valueOf(item.payload.getOrDefault("text", "")),
                        item.score
                ))
                .toList();
    }

    public void deleteByKnowledgeBaseId(UUID knowledgeBaseId) {
        runWithTimeout(() -> webClient.post()
                .uri("/collections/{name}/points/delete?wait=true", properties.qdrant().collectionName())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "filter", Map.of(
                                "must", List.of(Map.of("key", "knowledge_base_id", "match", Map.of("value", knowledgeBaseId.toString())))
                        )
                ))
                .retrieve()
                .toBodilessEntity()
                .block(Duration.ofSeconds(properties.qdrant().timeoutSeconds())), "Qdrant delete");
    }

    private <T> T runWithTimeout(java.util.function.Supplier<T> supplier, String operation) {
        try {
            return supplier.get();
        } catch (RuntimeException exception) {
            if (isTimeout(exception)) {
                throw new com.cloneai.common.exception.ApiException(
                        org.springframework.http.HttpStatus.BAD_GATEWAY,
                        operation + " timed out after " + properties.qdrant().timeoutSeconds() + "s"
                );
            }
            throw exception;
        }
    }

    private boolean isTimeout(RuntimeException exception) {
        return exception.getCause() instanceof TimeoutException
                || (exception.getMessage() != null && exception.getMessage().contains("Timeout on blocking read"));
    }

    public record RetrievedChunk(String sourceName, String text, double score) {
    }

    public static class SearchResponse {
        public List<SearchResult> result;
    }

    public static class SearchResult {
        public double score;
        @JsonProperty("payload")
        public Map<String, Object> payload;
    }
}
