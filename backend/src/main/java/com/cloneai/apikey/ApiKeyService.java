package com.cloneai.apikey;

import com.cloneai.bot.BotService;
import com.cloneai.common.domain.*;
import com.cloneai.common.exception.ApiException;
import com.cloneai.common.security.BotApiPrincipal;
import com.cloneai.common.util.EntityFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final BotService botService;
    private final Clock clock;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public ApiKeyService(ApiKeyRepository apiKeyRepository, BotService botService, Clock clock, PasswordEncoder passwordEncoder) {
        this.apiKeyRepository = apiKeyRepository;
        this.botService = botService;
        this.clock = clock;
        this.passwordEncoder = passwordEncoder;
    }

    public List<ApiKeyDtos.ApiKeyResponse> list(UUID userId, UUID botId) {
        botService.requireOwnedBot(userId, botId);
        expireIfNeeded();
        return apiKeyRepository.findAllByBotIdAndUserIdOrderByCreatedAtDesc(botId, userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public ApiKeyDtos.CreateApiKeyResponse create(UUID userId, UUID botId, ApiKeyDtos.CreateApiKeyRequest request) {
        Bot bot = botService.requireOwnedBot(userId, botId);
        String prefix = randomBase64(6);
        String secret = randomBase64(24);
        String plaintext = "sbp_" + prefix + "_" + secret;

        ApiKey apiKey = EntityFactory.init(new ApiKey(), clock);
        apiKey.setBot(bot);
        apiKey.setUser(bot.getUser());
        apiKey.setName(request.name().trim());
        apiKey.setKeyPrefix(prefix);
        apiKey.setKeyHash(passwordEncoder.encode(plaintext));
        apiKey.setStatus(ApiKeyStatus.ACTIVE);
        apiKey.setRateLimitPerMinute(request.rateLimitPerMinute());
        apiKey.setExpiresAt(request.expiresAt());
        apiKeyRepository.save(apiKey);

        return new ApiKeyDtos.CreateApiKeyResponse(apiKey.getId(), apiKey.getName(), apiKey.getKeyPrefix(), plaintext, apiKey.getRateLimitPerMinute(), apiKey.getExpiresAt());
    }

    public ApiKeyDtos.CreateApiKeyResponse rotate(UUID userId, UUID botId, UUID keyId) {
        ApiKey existing = requireOwnedKey(userId, botId, keyId);
        existing.setStatus(ApiKeyStatus.REVOKED);
        EntityFactory.touch(existing, clock);
        apiKeyRepository.save(existing);

        return create(userId, botId, new ApiKeyDtos.CreateApiKeyRequest(existing.getName() + " (rotated)", existing.getRateLimitPerMinute(), existing.getExpiresAt()));
    }

    public void revoke(UUID userId, UUID botId, UUID keyId) {
        ApiKey existing = requireOwnedKey(userId, botId, keyId);
        existing.setStatus(ApiKeyStatus.REVOKED);
        EntityFactory.touch(existing, clock);
        apiKeyRepository.save(existing);
    }

    public BotApiPrincipal authenticate(String rawKey) {
        expireIfNeeded();
        if (rawKey == null || !rawKey.startsWith("sbp_")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid API key");
        }
        String[] parts = rawKey.split("_", 3);
        if (parts.length != 3) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid API key");
        }
        String prefix = parts[1];
        ApiKey matched = apiKeyRepository.findAllByKeyPrefix(prefix).stream()
                .filter(candidate -> candidate.getStatus() == ApiKeyStatus.ACTIVE)
                .filter(candidate -> candidate.getExpiresAt() == null || candidate.getExpiresAt().isAfter(OffsetDateTime.now(clock)))
                .filter(candidate -> passwordEncoder.matches(rawKey, candidate.getKeyHash()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid API key"));

        matched.setLastUsedAt(OffsetDateTime.now(clock));
        EntityFactory.touch(matched, clock);
        apiKeyRepository.save(matched);

        return new BotApiPrincipal(matched.getId(), matched.getBot().getId(), matched.getUser().getId(), matched.getName());
    }

    public ApiKey requireOwnedKey(UUID userId, UUID botId, UUID keyId) {
        return apiKeyRepository.findByIdAndBotIdAndUserId(keyId, botId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "API key not found"));
    }

    public int requireRateLimit(UUID apiKeyId) {
        ApiKey apiKey = apiKeyRepository.findById(apiKeyId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "API key not found"));
        return apiKey.getRateLimitPerMinute();
    }

    private void expireIfNeeded() {
        List<ApiKey> expiring = apiKeyRepository.findAllByStatusAndExpiresAtBefore(ApiKeyStatus.ACTIVE, OffsetDateTime.now(clock));
        expiring.forEach(apiKey -> apiKey.setStatus(ApiKeyStatus.EXPIRED));
        if (!expiring.isEmpty()) {
            apiKeyRepository.saveAll(expiring);
        }
    }

    private String randomBase64(int bytes) {
        byte[] buffer = new byte[bytes];
        secureRandom.nextBytes(buffer);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer);
    }

    private ApiKeyDtos.ApiKeyResponse toResponse(ApiKey apiKey) {
        return new ApiKeyDtos.ApiKeyResponse(
                apiKey.getId(),
                apiKey.getName(),
                apiKey.getKeyPrefix(),
                apiKey.getStatus(),
                apiKey.getRateLimitPerMinute(),
                apiKey.getLastUsedAt(),
                apiKey.getExpiresAt(),
                apiKey.getCreatedAt()
        );
    }
}
