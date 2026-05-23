package com.oleg.demo.ai;

import com.oleg.demo.interaction.InteractionDirection;
import com.oleg.demo.interaction.UserInteractionLog;
import com.oleg.demo.interaction.UserInteractionLogRepository;
import com.oleg.demo.task.Task;
import com.oleg.demo.task.TaskRepository;
import com.oleg.demo.task.TaskStatus;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiContextService {

    private static final int ACTIVE_TASK_LIMIT = 10;
    private static final int UPCOMING_REMINDER_LIMIT = 5;
    private static final int RECENT_DONE_TASK_LIMIT = 5;
    private static final int HISTORY_MESSAGE_LIMIT = 12;
    private static final int MAX_MESSAGE_LENGTH = 240;
    private static final DateTimeFormatter REMINDER_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    private final TaskRepository taskRepository;
    private final UserInteractionLogRepository interactionLogRepository;
    private final Clock clock;
    private final ZoneId appZoneId;

    public AiContextService(TaskRepository taskRepository,
                            UserInteractionLogRepository interactionLogRepository,
                            Clock clock,
                            ZoneId appZoneId) {
        this.taskRepository = taskRepository;
        this.interactionLogRepository = interactionLogRepository;
        this.clock = clock;
        this.appZoneId = appZoneId;
    }

    @Transactional(readOnly = true)
    public String buildContext(Long chatId) {
        List<String> sections = new ArrayList<>();

        String activeTasks = formatActiveTasks(chatId);
        if (!activeTasks.isBlank()) {
            sections.add(activeTasks);
        }

        String upcomingReminders = formatUpcomingReminders(chatId);
        if (!upcomingReminders.isBlank()) {
            sections.add(upcomingReminders);
        }

        String recentDoneTasks = formatRecentDoneTasks(chatId);
        if (!recentDoneTasks.isBlank()) {
            sections.add(recentDoneTasks);
        }

        String recentHistory = formatRecentHistory(chatId);
        if (!recentHistory.isBlank()) {
            sections.add(recentHistory);
        }

        return String.join("\n\n", sections);
    }

    private String formatActiveTasks(Long chatId) {
        List<Task> tasks = taskRepository.findAllByChatIdAndStatusOrderByUserTaskNumberAsc(chatId, TaskStatus.PENDING);
        if (tasks.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder("Активные задачи:\n");
        tasks.stream()
                .limit(ACTIVE_TASK_LIMIT)
                .forEach(task -> builder.append("- #")
                        .append(task.getUserTaskNumber())
                        .append(": ")
                        .append(task.getDescription())
                        .append('\n'));

        if (tasks.size() > ACTIVE_TASK_LIMIT) {
            builder.append("- ... еще ").append(tasks.size() - ACTIVE_TASK_LIMIT).append(" задач\n");
        }
        return builder.toString().trim();
    }

    private String formatUpcomingReminders(Long chatId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Task> tasks = taskRepository
                .findAllByChatIdAndStatusAndRemindedAtIsNullAndRemindAtGreaterThanEqualOrderByRemindAtAsc(
                        chatId, TaskStatus.PENDING, now, PageRequest.of(0, UPCOMING_REMINDER_LIMIT));
        if (tasks.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder("Ближайшие напоминания:\n");
        for (Task task : tasks) {
            builder.append("- ")
                    .append(formatReminderTime(task.getRemindAt()))
                    .append(" -> #")
                    .append(task.getUserTaskNumber())
                    .append(": ")
                    .append(task.getDescription())
                    .append('\n');
        }
        return builder.toString().trim();
    }

    private String formatRecentDoneTasks(Long chatId) {
        List<Task> tasks = taskRepository.findAllByChatIdAndStatusOrderByCreatedAtDesc(
                chatId, TaskStatus.DONE, PageRequest.of(0, RECENT_DONE_TASK_LIMIT));
        if (tasks.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder("Недавно выполненные задачи:\n");
        for (Task task : tasks) {
            builder.append("- #")
                    .append(task.getUserTaskNumber())
                    .append(": ")
                    .append(task.getDescription())
                    .append('\n');
        }
        return builder.toString().trim();
    }

    private String formatRecentHistory(Long chatId) {
        List<UserInteractionLog> logs = interactionLogRepository.findByChatIdOrderByCreatedAtDesc(
                chatId, PageRequest.of(0, HISTORY_MESSAGE_LIMIT));
        if (logs.isEmpty()) {
            return "";
        }

        List<UserInteractionLog> orderedLogs = logs.stream()
                .sorted(Comparator.comparing(UserInteractionLog::getCreatedAt))
                .toList();

        StringBuilder builder = new StringBuilder("Недавняя история диалога:\n");
        for (UserInteractionLog log : orderedLogs) {
            builder.append("- ")
                    .append(log.getDirection() == InteractionDirection.USER ? "USER" : "BOT")
                    .append(": ")
                    .append(truncate(log.getMessageText()))
                    .append('\n');
        }
        return builder.toString().trim();
    }

    private String formatReminderTime(OffsetDateTime remindAt) {
        return remindAt.atZoneSameInstant(appZoneId).format(REMINDER_TIME_FORMATTER);
    }

    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= MAX_MESSAGE_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_MESSAGE_LENGTH - 1) + "…";
    }
}
