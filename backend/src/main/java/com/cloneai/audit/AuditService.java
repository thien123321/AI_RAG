package com.cloneai.audit;

import com.cloneai.common.domain.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AuditService {

    private final ChatHistoryRepository chatHistoryRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AuditService(ChatHistoryRepository chatHistoryRepository, ObjectMapper objectMapper, Clock clock) {
        this.chatHistoryRepository = chatHistoryRepository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public void saveChat(Bot bot, User user, ApiKey apiKey, ChatChannel channel, String message, String answer, List<?> sources, long latencyMs) {
        ChatHistory history = new ChatHistory();
        history.setId(UUID.randomUUID());
        history.setBot(bot);
        history.setUser(user);
        history.setApiKey(apiKey);
        history.setChannel(channel);
        history.setUserMessage(message);
        history.setAssistantMessage(answer);
        history.setLatencyMs(latencyMs);
        history.setCreatedAt(OffsetDateTime.now(clock));
        try {
            history.setRetrievedSourcesJson(objectMapper.writeValueAsString(sources));
        } catch (JsonProcessingException ignored) {
            history.setRetrievedSourcesJson("[]");
        }
        chatHistoryRepository.save(history);
    }
}
