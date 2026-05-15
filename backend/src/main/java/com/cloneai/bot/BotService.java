package com.cloneai.bot;

import com.cloneai.common.domain.*;
import com.cloneai.common.exception.ApiException;
import com.cloneai.common.util.EntityFactory;
import com.cloneai.common.util.SlugUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class BotService {

    private final BotRepository botRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public BotService(BotRepository botRepository, UserRepository userRepository, Clock clock) {
        this.botRepository = botRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public List<BotDtos.BotResponse> list(UUID userId) {
        return botRepository.findAllByUserIdOrderByUpdatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    public BotDtos.BotResponse create(UUID userId, BotDtos.CreateBotRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        Bot bot = EntityFactory.init(new Bot(), clock);
        bot.setUser(user);
        bot.setName(request.name().trim());
        bot.setSlug(uniqueSlug(userId, request.name()));
        bot.setSystemPrompt(request.systemPrompt().trim());
        bot.setWelcomeMessage(request.welcomeMessage().trim());
        bot.setModelName(request.modelName().trim());
        bot.setTemperature(request.temperature());
        bot.setTopK(request.topK());
        bot.setTopP(request.topP());
        bot.setRetrievalTopK(request.retrievalTopK());
        bot.setStatus(BotStatus.ACTIVE);
        return toResponse(botRepository.save(bot));
    }

    public BotDtos.BotResponse get(UUID userId, UUID botId) {
        return toResponse(requireOwnedBot(userId, botId));
    }

    public Bot requireOwnedBot(UUID userId, UUID botId) {
        return botRepository.findByIdAndUserId(botId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bot not found"));
    }

    public BotDtos.BotResponse update(UUID userId, UUID botId, BotDtos.UpdateBotRequest request) {
        Bot bot = requireOwnedBot(userId, botId);
        bot.setName(request.name().trim());
        bot.setSlug(uniqueSlugForUpdate(userId, botId, request.name()));
        bot.setSystemPrompt(request.systemPrompt().trim());
        bot.setWelcomeMessage(request.welcomeMessage().trim());
        bot.setModelName(request.modelName().trim());
        bot.setTemperature(request.temperature());
        bot.setTopK(request.topK());
        bot.setTopP(request.topP());
        bot.setRetrievalTopK(request.retrievalTopK());
        bot.setStatus(request.status());
        EntityFactory.touch(bot, clock);
        return toResponse(botRepository.save(bot));
    }

    public void delete(UUID userId, UUID botId) {
        Bot bot = requireOwnedBot(userId, botId);
        botRepository.delete(bot);
    }

    private String uniqueSlug(UUID userId, String name) {
        String base = SlugUtils.toSlug(name);
        String slug = base;
        int suffix = 1;
        while (botRepository.existsByUserIdAndSlug(userId, slug)) {
            slug = base + "-" + suffix++;
        }
        return slug;
    }

    private String uniqueSlugForUpdate(UUID userId, UUID botId, String name) {
        String base = SlugUtils.toSlug(name);
        String slug = base;
        int suffix = 1;
        while (botRepository.existsByUserIdAndSlug(userId, slug)) {
            Bot existing = botRepository.findByIdAndUserId(botId, userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bot not found"));
            if (existing.getSlug().equals(slug)) {
                return slug;
            }
            slug = base + "-" + suffix++;
        }
        return slug;
    }

    private BotDtos.BotResponse toResponse(Bot bot) {
        return new BotDtos.BotResponse(
                bot.getId(),
                bot.getName(),
                bot.getSlug(),
                bot.getSystemPrompt(),
                bot.getWelcomeMessage(),
                bot.getModelName(),
                bot.getTemperature(),
                bot.getTopK(),
                bot.getTopP(),
                bot.getRetrievalTopK(),
                bot.getStatus(),
                bot.getCreatedAt(),
                bot.getUpdatedAt()
        );
    }
}
