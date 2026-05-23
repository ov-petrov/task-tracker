package com.oleg.demo.interaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "user_interaction_logs")
public class UserInteractionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chat_id", nullable = false)
    private Long chatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InteractionDirection direction;

    @Column(name = "message_text", nullable = false, columnDefinition = "TEXT")
    private String messageText;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected UserInteractionLog() {
    }

    public UserInteractionLog(Long chatId, InteractionDirection direction, String messageText, OffsetDateTime createdAt) {
        this.chatId = chatId;
        this.direction = direction;
        this.messageText = messageText;
        this.createdAt = createdAt;
    }

    public Long getChatId() {
        return chatId;
    }

    public InteractionDirection getDirection() {
        return direction;
    }

    public String getMessageText() {
        return messageText;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
