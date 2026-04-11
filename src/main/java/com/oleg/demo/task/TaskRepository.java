package com.oleg.demo.task;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByChatIdOrderByIdAsc(Long chatId);

    List<Task> findAllByChatIdAndStatusOrderByIdAsc(Long chatId, TaskStatus status);

    Optional<Task> findByIdAndChatId(Long id, Long chatId);

    long countByChatId(Long chatId);

    long countByChatIdAndStatus(Long chatId, TaskStatus status);

    long deleteByChatIdAndStatus(Long chatId, TaskStatus status);
}
