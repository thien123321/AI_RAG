package com.cloneai.common.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "bots")
public class Bot extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String slug;

    @Column(name = "system_prompt", nullable = false, columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(name = "welcome_message", nullable = false, columnDefinition = "TEXT")
    private String welcomeMessage;

    @Column(name = "model_name", nullable = false)
    private String modelName;

    @Column(nullable = false)
    private double temperature;

    @Column(name = "top_k", nullable = false)
    private int topK;

    @Column(name = "top_p", nullable = false)
    private double topP;

    @Column(name = "retrieval_top_k", nullable = false)
    private int retrievalTopK;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BotStatus status;
}
