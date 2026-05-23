package com.oleg.demo.task;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByChatIdOrderByUserTaskNumberAsc(Long chatId);

    List<Task> findAllByChatIdAndStatusOrderByUserTaskNumberAsc(Long chatId, TaskStatus status);

    List<Task> findAllByChatIdAndStatusOrderByCreatedAtDesc(Long chatId, TaskStatus status, Pageable pageable);

    List<Task> findAllByChatIdAndStatusAndRemindedAtIsNullAndRemindAtGreaterThanEqualOrderByRemindAtAsc(
            Long chatId, TaskStatus status, OffsetDateTime remindAt, Pageable pageable);

    Optional<Task> findByChatIdAndUserTaskNumber(Long chatId, Long userTaskNumber);

    List<Task> findAllByStatusAndRemindedAtIsNullAndRemindAtLessThanEqual(TaskStatus status, java.time.OffsetDateTime now);

    @Query("select coalesce(max(t.userTaskNumber), 0) from Task t where t.chatId = :chatId")
    long findMaxUserTaskNumber(Long chatId);

    long countByChatId(Long chatId);

    long countByChatIdAndStatus(Long chatId, TaskStatus status);

    long deleteByChatIdAndStatus(Long chatId, TaskStatus status);
}
