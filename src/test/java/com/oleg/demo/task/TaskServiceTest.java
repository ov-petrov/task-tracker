package com.oleg.demo.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void createTaskRejectsBlankDescription() {
        assertThrows(IllegalArgumentException.class, () -> taskService.createTask(1L, "   "));
    }

    @Test
    void markDoneUpdatesStatus() {
        Task task = new Task(1L, "test", TaskStatus.PENDING, java.time.OffsetDateTime.now());
        when(taskRepository.findByIdAndChatId(5L, 1L)).thenReturn(Optional.of(task));

        Task updatedTask = taskService.markDone(1L, 5L);

        assertEquals(TaskStatus.DONE, updatedTask.getStatus());
    }

    @Test
    void deleteTaskRemovesEntity() {
        Task task = new Task(1L, "test", TaskStatus.PENDING, java.time.OffsetDateTime.now());
        when(taskRepository.findByIdAndChatId(7L, 1L)).thenReturn(Optional.of(task));

        taskService.deleteTask(1L, 7L);

        verify(taskRepository).delete(task);
    }

    @Test
    void clearDoneTasksReturnsDeletedCount() {
        when(taskRepository.deleteByChatIdAndStatus(1L, TaskStatus.DONE)).thenReturn(3L);

        long deleted = taskService.clearDoneTasks(1L);

        assertEquals(3L, deleted);
    }

    @Test
    void getStatsReturnsExpectedCounters() {
        when(taskRepository.countByChatId(1L)).thenReturn(5L);
        when(taskRepository.countByChatIdAndStatus(1L, TaskStatus.DONE)).thenReturn(2L);

        TaskService.TaskStats stats = taskService.getStats(1L);

        assertEquals(5L, stats.total());
        assertEquals(3L, stats.pending());
        assertEquals(2L, stats.done());
    }
}
