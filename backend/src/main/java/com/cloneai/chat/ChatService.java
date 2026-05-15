package com.cloneai.chat;

import com.cloneai.audit.AuditService;
import com.cloneai.bot.BotService;
import com.cloneai.common.domain.*;
import com.cloneai.common.exception.ApiException;
import com.cloneai.common.security.BotApiPrincipal;
import com.cloneai.knowledge.QdrantService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ChatService {

    private final BotService botService;
    private final UserRepository userRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final QdrantService qdrantService;
    private final AiGatewayService aiGatewayService;
    private final AuditService auditService;
    private final Clock clock;

    public ChatService(
            BotService botService,
            UserRepository userRepository,
            ApiKeyRepository apiKeyRepository,
            KnowledgeBaseRepository knowledgeBaseRepository,
            QdrantService qdrantService,
            AiGatewayService aiGatewayService,
            AuditService auditService,
            Clock clock
    ) {
        this.botService = botService;
        this.userRepository = userRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.qdrantService = qdrantService;
        this.aiGatewayService = aiGatewayService;
        this.auditService = auditService;
        this.clock = clock;
    }

    public ChatDtos.ChatResponse chatForDashboard(UUID userId, UUID botId, ChatDtos.ChatRequest request) {
        Bot bot = botService.requireOwnedBot(userId, botId);
        User user = userRepository.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return runChat(bot, user, null, ChatChannel.DASHBOARD, request);
    }

    public ChatDtos.ChatResponse chatForPublic(BotApiPrincipal principal, ChatDtos.ChatRequest request) {
        Bot bot = botService.requireOwnedBot(principal.userId(), principal.botId());
        ApiKey apiKey = apiKeyRepository.findById(principal.apiKeyId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "API key not found"));
        return runChat(bot, null, apiKey, ChatChannel.PUBLIC, request);
    }

    private ChatDtos.ChatResponse runChat(Bot bot, User user, ApiKey apiKey, ChatChannel channel, ChatDtos.ChatRequest request) {
        Instant start = Instant.now(clock);
        long completedFiles = knowledgeBaseRepository.countByBotIdAndProcessingStatus(bot.getId(), ProcessingStatus.COMPLETED);
        long activeIngestionFiles = knowledgeBaseRepository.countByBotIdAndProcessingStatusIn(
                bot.getId(),
                java.util.EnumSet.of(ProcessingStatus.PENDING, ProcessingStatus.PROCESSING)
        );
        if (completedFiles == 0 && activeIngestionFiles > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Knowledge base is still processing. Wait until the file status is COMPLETED.");
        }
        if (completedFiles == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No completed knowledge files are available. Upload or retry a document first.");
        }

        List<QdrantService.RetrievedChunk> retrieved = qdrantService.search(bot.getId(), request.message(), bot.getRetrievalTopK());
        String context = retrieved.stream()
                .map(chunk -> "- [%s | %.4f] %s".formatted(chunk.sourceName(), chunk.score(), chunk.text()))
                .reduce("", (left, right) -> left + "\n" + right)
                .trim();

        String prompt = """
                You are a helpful AI assistant for a custom knowledge bot.
                Follow the system instruction strictly.

                System instruction:
                %s

                Knowledge base context:
                %s

                User question:
                %s

                Rules:
                - If the context is insufficient, say you do not know based on the uploaded files.
                - Answer in Vietnamese unless the user clearly asks for another language.
                - Cite source names inline when useful.
                """.formatted(bot.getSystemPrompt(), context.isBlank() ? "No matching context found." : context, request.message());

        AiGatewayService.ChatResult aiResult = aiGatewayService.generateAnswer(
                bot.getModelName(),
                prompt,
                bot.getTemperature(),
                bot.getTopP()
        );
        List<ChatDtos.SourceResponse> sources = retrieved.stream()
                .map(chunk -> new ChatDtos.SourceResponse(chunk.sourceName(), shorten(chunk.text()), chunk.score()))
                .toList();
        long latency = Duration.between(start, Instant.now(clock)).toMillis();
        auditService.saveChat(bot, user, apiKey, channel, request.message(), aiResult.answer(), sources, latency);
        return new ChatDtos.ChatResponse(
                aiResult.answer(),
                sources,
                new ChatDtos.UsageResponse(aiResult.promptTokens(), aiResult.completionTokens()),
                request.sessionId() == null || request.sessionId().isBlank() ? UUID.randomUUID().toString() : request.sessionId()
        );
    }

    private String shorten(String text) {
        return text.length() <= 220 ? text : text.substring(0, 220) + "...";
    }
}
