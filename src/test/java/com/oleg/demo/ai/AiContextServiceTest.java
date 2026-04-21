package com.oleg.demo.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.oleg.demo.interaction.InteractionDirection;
import com.oleg.demo.interaction.UserInteractionLog;
import com.oleg.demo.interaction.UserInteractionLogRepository;
import com.oleg.demo.task.Task;
import com.oleg.demo.task.TaskRepository;
import com.oleg.demo.task.TaskStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiContextServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserInteractionLogRepository interactionLogRepository;

    @Test
    void buildContextIncludesTasksRemindersAndHistory() {
        AiContextService service = serviceAt("2026-04-21T11:00:00Z");

        Task pendingTask = new Task(
                1L, 2L, "подготовить отчет", TaskStatus.PENDING, OffsetDateTime.now(), OffsetDateTime.parse("2026-04-21T12:30:00Z"));
        Task doneTask = new Task(
                1L, 1L, "созвон с командой", TaskStatus.DONE, OffsetDateTime.now(), null);
        UserInteractionLog userLog = new UserInteractionLog(
                1L, InteractionDirection.USER, "Что у меня сегодня по задачам?", OffsetDateTime.parse("2026-04-21T10:50:00Z"));
        UserInteractionLog botLog = new UserInteractionLog(
                1L, InteractionDirection.BOT, "У тебя одна активная задача.", OffsetDateTime.parse("2026-04-21T10:51:00Z"));

        when(taskRepository.findAllByChatIdAndStatusOrderByUserTaskNumberAsc(1L, TaskStatus.PENDING))
                .thenReturn(List.of(pendingTask));
        when(taskRepository.findAllByChatIdAndStatusAndRemindedAtIsNullAndRemindAtGreaterThanEqualOrderByRemindAtAsc(
                ArgumentMatchers.eq(1L), ArgumentMatchers.eq(TaskStatus.PENDING), ArgumentMatchers.any(), ArgumentMatchers.any()))
                .thenReturn(List.of(pendingTask));
        when(taskRepository.findAllByChatIdAndStatusOrderByCreatedAtDesc(
                ArgumentMatchers.eq(1L), ArgumentMatchers.eq(TaskStatus.DONE), ArgumentMatchers.any()))
                .thenReturn(List.of(doneTask));
        when(interactionLogRepository.findByChatIdOrderByCreatedAtDesc(ArgumentMatchers.eq(1L), ArgumentMatchers.any()))
                .thenReturn(List.of(botLog, userLog));

        String context = service.buildContext(1L);

        assertTrue(context.contains("Активные задачи:"));
        assertTrue(context.contains("#2: подготовить отчет"));
        assertTrue(context.contains("Ближайшие напоминания:"));
        assertTrue(context.contains("21.04 15:30 -> #2: подготовить отчет"));
        assertTrue(context.contains("Недавно выполненные задачи:"));
        assertTrue(context.contains("#1: созвон с командой"));
        assertTrue(context.contains("Недавняя история диалога:"));
        assertTrue(context.contains("USER: Что у меня сегодня по задачам?"));
        assertTrue(context.contains("BOT: У тебя одна активная задача."));
    }

    private AiContextService serviceAt(String timestamp) {
        Clock clock = Clock.fixed(Instant.parse(timestamp), ZoneOffset.UTC);
        return new AiContextService(taskRepository, interactionLogRepository, clock, ZoneId.of("Europe/Moscow"));
    }
}
