package com.cloneai.common.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ChatHistoryRepository extends JpaRepository<ChatHistory, UUID> {
}

