package com.oleg.demo.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "ai_interactions")
public class AiInteraction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chat_id", nullable = false)
    private Long chatId;

    @Column(name = "prompt_code", nullable = false, length = 100)
    private String promptCode;

    @Column(name = "user_message", nullable = false, columnDefinition = "TEXT")
    private String userMessage;

    @Column(name = "model_response", columnDefinition = "TEXT")
    private String modelResponse;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected AiInteraction() {
    }

    public AiInteraction(Long chatId, String promptCode, String userMessage, String modelResponse, OffsetDateTime createdAt) {
        this.chatId = chatId;
        this.promptCode = promptCode;
        this.userMessage = userMessage;
        this.modelResponse = modelResponse;
        this.createdAt = createdAt;
    }
}
