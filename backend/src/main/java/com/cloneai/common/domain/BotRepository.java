package com.cloneai.common.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BotRepository extends JpaRepository<Bot, UUID> {
    List<Bot> findAllByUserIdOrderByUpdatedAtDesc(UUID userId);
    Optional<Bot> findByIdAndUserId(UUID id, UUID userId);
    boolean existsByUserIdAndSlug(UUID userId, String slug);
}

