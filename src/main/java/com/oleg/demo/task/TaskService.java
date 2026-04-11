package com.oleg.demo.task;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional
    public Task createTask(Long chatId, String description) {
        String normalizedDescription = description == null ? "" : description.trim();
        if (normalizedDescription.isEmpty()) {
            throw new IllegalArgumentException("Task description must not be empty.");
        }

        Task task = new Task(chatId, normalizedDescription, TaskStatus.PENDING, OffsetDateTime.now());
        return taskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<Task> getAllTasks(Long chatId) {
        return taskRepository.findAllByChatIdOrderByIdAsc(chatId);
    }

    @Transactional(readOnly = true)
    public List<Task> getPendingTasks(Long chatId) {
        return taskRepository.findAllByChatIdAndStatusOrderByIdAsc(chatId, TaskStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<Task> getDoneTasks(Long chatId) {
        return taskRepository.findAllByChatIdAndStatusOrderByIdAsc(chatId, TaskStatus.DONE);
    }

    @Transactional
    public Task markDone(Long chatId, Long taskId) {
        Task task = taskRepository.findByIdAndChatId(taskId, chatId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId));
        task.markDone();
        return task;
    }

    @Transactional
    public void deleteTask(Long chatId, Long taskId) {
        Task task = taskRepository.findByIdAndChatId(taskId, chatId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId));
        taskRepository.delete(task);
    }

    @Transactional
    public long clearDoneTasks(Long chatId) {
        return taskRepository.deleteByChatIdAndStatus(chatId, TaskStatus.DONE);
    }

    @Transactional(readOnly = true)
    public TaskStats getStats(Long chatId) {
        long total = taskRepository.countByChatId(chatId);
        long done = taskRepository.countByChatIdAndStatus(chatId, TaskStatus.DONE);
        long pending = total - done;
        return new TaskStats(total, pending, done);
    }

    public record TaskStats(long total, long pending, long done) {
    }
}
