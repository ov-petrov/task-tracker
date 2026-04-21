package com.oleg.demo.task;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private static final Pattern REMINDER_TIME_PATTERN = Pattern.compile(
            "(?iu)(?:^|\\s)(?:к|в)\\s+(\\d{1,2})[.:](\\d{2})(?=$|\\s|[.,;!?])");
    private static final Pattern REMINDER_DAY_PATTERN = Pattern.compile("(?iu)(?:^|\\s|[(),.;:!?-])(сегодня|завтра)(?=$|\\s|[(),.;:!?-])");
    private static final Pattern REMINDER_OFFSET_PATTERN = Pattern.compile(
            "(?iu)(?:^|\\s|[(),.;:!?-])за\\s+(\\d{1,3})\\s+(мин(?:ут\\p{L}*)?|час\\p{L}*)(?=$|\\s|[(),.;:!?-])");

    private final TaskRepository taskRepository;
    private final Clock clock;

    public TaskService(TaskRepository taskRepository, Clock clock) {
        this.taskRepository = taskRepository;
        this.clock = clock;
    }

    @Transactional
    public Task createTask(Long chatId, String description) {
        String normalizedDescription = description == null ? "" : description.trim();
        if (normalizedDescription.isEmpty()) {
            throw new IllegalArgumentException("Task description must not be empty.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        Long userTaskNumber = taskRepository.findMaxUserTaskNumber(chatId) + 1;
        OffsetDateTime remindAt = resolveReminderTime(normalizedDescription, now).orElse(null);

        Task task = new Task(chatId, userTaskNumber, normalizedDescription, TaskStatus.PENDING, now, remindAt);
        return taskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<Task> getAllTasks(Long chatId) {
        return taskRepository.findAllByChatIdOrderByUserTaskNumberAsc(chatId);
    }

    @Transactional(readOnly = true)
    public List<Task> getPendingTasks(Long chatId) {
        return taskRepository.findAllByChatIdAndStatusOrderByUserTaskNumberAsc(chatId, TaskStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<Task> getDoneTasks(Long chatId) {
        return taskRepository.findAllByChatIdAndStatusOrderByUserTaskNumberAsc(chatId, TaskStatus.DONE);
    }

    @Transactional
    public Task markDone(Long chatId, Long userTaskNumber) {
        Task task = findUserTask(chatId, userTaskNumber);
        task.markDone();
        return task;
    }

    @Transactional
    public void deleteTask(Long chatId, Long userTaskNumber) {
        Task task = findUserTask(chatId, userTaskNumber);
        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public List<Task> getDueReminders(OffsetDateTime now) {
        return taskRepository.findAllByStatusAndRemindedAtIsNullAndRemindAtLessThanEqual(TaskStatus.PENDING, now);
    }

    @Transactional
    public void markReminded(Task task, OffsetDateTime remindedAt) {
        task.markReminded(remindedAt);
        taskRepository.save(task);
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

    private Task findUserTask(Long chatId, Long userTaskNumber) {
        return taskRepository.findByChatIdAndUserTaskNumber(chatId, userTaskNumber)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + userTaskNumber));
    }

    private Optional<OffsetDateTime> resolveReminderTime(String description, OffsetDateTime now) {
        Matcher matcher = REMINDER_TIME_PATTERN.matcher(description);
        if (!matcher.find()) {
            return Optional.empty();
        }

        int hour = Integer.parseInt(matcher.group(1));
        int minute = Integer.parseInt(matcher.group(2));
        if (hour > 23 || minute > 59) {
            return Optional.empty();
        }

        LocalDate taskDate = resolveTaskDate(description, now.toLocalDate());
        OffsetDateTime taskTime = now.with(taskDate)
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0)
                .withNano(0);
        if (!hasExplicitDay(description) && taskTime.isBefore(now)) {
            taskTime = taskTime.plusDays(1);
        }

        return Optional.of(taskTime.minus(resolveReminderOffset(description)).truncatedTo(ChronoUnit.MINUTES));
    }

    private Duration resolveReminderOffset(String description) {
        Matcher matcher = REMINDER_OFFSET_PATTERN.matcher(description);
        if (!matcher.find()) {
            return Duration.ofMinutes(20);
        }

        long amount = Long.parseLong(matcher.group(1));
        String unit = matcher.group(2).toLowerCase();

        if (unit.startsWith("час")) {
            return Duration.ofHours(amount);
        }
        return Duration.ofMinutes(amount);
    }

    private LocalDate resolveTaskDate(String description, LocalDate today) {
        Matcher matcher = REMINDER_DAY_PATTERN.matcher(description);
        if (!matcher.find()) {
            return today;
        }

        String dayToken = matcher.group(1).toLowerCase();
        if ("завтра".equals(dayToken)) {
            return today.plusDays(1);
        }
        return today;
    }

    private boolean hasExplicitDay(String description) {
        return REMINDER_DAY_PATTERN.matcher(description).find();
    }
}
