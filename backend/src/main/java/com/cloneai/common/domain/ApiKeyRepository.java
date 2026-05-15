package com.cloneai.common.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {
    List<ApiKey> findAllByBotIdAndUserIdOrderByCreatedAtDesc(UUID botId, UUID userId);
    Optional<ApiKey> findByIdAndBotIdAndUserId(UUID id, UUID botId, UUID userId);
    List<ApiKey> findAllByKeyPrefix(String keyPrefix);
    List<ApiKey> findAllByStatusAndExpiresAtBefore(ApiKeyStatus status, OffsetDateTime expiresAt);
}

