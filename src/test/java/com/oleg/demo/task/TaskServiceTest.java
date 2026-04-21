package com.oleg.demo.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Test
    void createTaskRejectsBlankDescription() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");

        assertThrows(IllegalArgumentException.class, () -> taskService.createTask(1L, "   "));
    }

    @Test
    void markDoneUpdatesStatus() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");
        Task task = new Task(1L, 5L, "test", TaskStatus.PENDING, OffsetDateTime.now(), null);
        when(taskRepository.findByChatIdAndUserTaskNumber(1L, 5L)).thenReturn(Optional.of(task));

        Task updatedTask = taskService.markDone(1L, 5L);

        assertEquals(TaskStatus.DONE, updatedTask.getStatus());
    }

    @Test
    void deleteTaskRemovesEntity() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");
        Task task = new Task(1L, 7L, "test", TaskStatus.PENDING, OffsetDateTime.now(), null);
        when(taskRepository.findByChatIdAndUserTaskNumber(1L, 7L)).thenReturn(Optional.of(task));

        taskService.deleteTask(1L, 7L);

        verify(taskRepository).delete(task);
    }

    @Test
    void clearDoneTasksReturnsDeletedCount() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");
        when(taskRepository.deleteByChatIdAndStatus(1L, TaskStatus.DONE)).thenReturn(3L);

        long deleted = taskService.clearDoneTasks(1L);

        assertEquals(3L, deleted);
    }

    @Test
    void getStatsReturnsExpectedCounters() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");
        when(taskRepository.countByChatId(1L)).thenReturn(5L);
        when(taskRepository.countByChatIdAndStatus(1L, TaskStatus.DONE)).thenReturn(2L);

        TaskService.TaskStats stats = taskService.getStats(1L);

        assertEquals(5L, stats.total());
        assertEquals(3L, stats.pending());
        assertEquals(2L, stats.done());
    }

    @Test
    void createTaskAssignsNextNumberPerChat() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");
        when(taskRepository.findMaxUserTaskNumber(10L)).thenReturn(2L);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task task = taskService.createTask(10L, "new task");

        assertEquals(3L, task.getUserTaskNumber());
        assertEquals("new task", task.getDescription());
    }

    @Test
    void createTaskExtractsReminderTwentyMinutesBeforeTaskTime() {
        TaskService taskService = serviceAt("2026-04-21T10:00:00Z");
        when(taskRepository.findMaxUserTaskNumber(10L)).thenReturn(0L);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task task = taskService.createTask(10L, "отвести ребенка на занятие к 18.10");

        assertNotNull(task.getRemindAt());
        assertEquals(17, task.getRemindAt().getHour());
        assertEquals(50, task.getRemindAt().getMinute());
    }

    @Test
    void createTaskExtractsReminderFifteenMinutesBeforeTodayTime() {
        TaskService taskService = serviceAt("2026-04-21T12:00:00Z");
        when(taskRepository.findMaxUserTaskNumber(10L)).thenReturn(0L);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task task = taskService.createTask(10L, "сегодня в 14.30, напомни за 15 минут до события");

        assertNotNull(task.getRemindAt());
        assertEquals(14, task.getRemindAt().getHour());
        assertEquals(15, task.getRemindAt().getMinute());
        assertEquals(21, task.getRemindAt().getDayOfMonth());
    }

    @Test
    void createTaskExtractsReminderForTomorrowTime() {
        TaskService taskService = serviceAt("2026-04-21T22:00:00Z");
        when(taskRepository.findMaxUserTaskNumber(10L)).thenReturn(0L);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task task = taskService.createTask(10L, "завтра в 09:00 позвонить врачу");

        assertNotNull(task.getRemindAt());
        assertEquals(8, task.getRemindAt().getHour());
        assertEquals(40, task.getRemindAt().getMinute());
        assertEquals(22, task.getRemindAt().getDayOfMonth());
    }

    private TaskService serviceAt(String timestamp) {
        Clock clock = Clock.fixed(Instant.parse(timestamp), ZoneOffset.UTC);
        return new TaskService(taskRepository, clock);
    }
}
