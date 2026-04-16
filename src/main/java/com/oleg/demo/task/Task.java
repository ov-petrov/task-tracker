package com.oleg.demo.task;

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
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chat_id", nullable = false)
    private Long chatId;

    @Column(name = "user_task_number", nullable = false)
    private Long userTaskNumber;

    @Column(nullable = false, length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "remind_at")
    private OffsetDateTime remindAt;

    @Column(name = "reminded_at")
    private OffsetDateTime remindedAt;

    protected Task() {
    }

    public Task(Long chatId, Long userTaskNumber, String description, TaskStatus status,
                OffsetDateTime createdAt, OffsetDateTime remindAt) {
        this.chatId = chatId;
        this.userTaskNumber = userTaskNumber;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
        this.remindAt = remindAt;
    }

    public Long getId() {
        return id;
    }

    public Long getChatId() {
        return chatId;
    }

    public Long getUserTaskNumber() {
        return userTaskNumber;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getRemindAt() {
        return remindAt;
    }

    public OffsetDateTime getRemindedAt() {
        return remindedAt;
    }

    public void markDone() {
        this.status = TaskStatus.DONE;
    }

    public void markReminded(OffsetDateTime remindedAt) {
        this.remindedAt = remindedAt;
    }
}
