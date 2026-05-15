package com.cloneai.common.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

public interface KnowledgeBaseRepository extends JpaRepository<KnowledgeBase, UUID> {
    List<KnowledgeBase> findAllByBotIdAndUserIdOrderByCreatedAtDesc(UUID botId, UUID userId);
    Optional<KnowledgeBase> findByIdAndBotIdAndUserId(UUID id, UUID botId, UUID userId);
    List<KnowledgeBase> findAllByProcessingStatusIn(Collection<ProcessingStatus> statuses);
    long countByBotIdAndProcessingStatus(UUID botId, ProcessingStatus status);
    long countByBotIdAndProcessingStatusIn(UUID botId, Collection<ProcessingStatus> statuses);
}
