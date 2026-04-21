package com.oleg.demo.bot;

import com.oleg.demo.task.Task;
import com.oleg.demo.task.TaskService;
import com.oleg.demo.interaction.InteractionDirection;
import com.oleg.demo.interaction.UserInteractionLogService;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TaskReminderScheduler {

    private final TaskService taskService;
    private final TelegramMessageSender messageSender;
    private final UserInteractionLogService interactionLogService;
    private final Clock clock;

    public TaskReminderScheduler(TaskService taskService,
                                 TelegramMessageSender messageSender,
                                 UserInteractionLogService interactionLogService,
                                 Clock clock) {
        this.taskService = taskService;
        this.messageSender = messageSender;
        this.interactionLogService = interactionLogService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${reminders.poll-interval-ms:60000}")
    public void sendDueReminders() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        for (Task task : taskService.getDueReminders(now)) {
            String reminder = formatReminder(task);
            messageSender.sendMessage(task.getChatId(), reminder, null);
            interactionLogService.log(task.getChatId(), InteractionDirection.BOT, reminder);
            taskService.markReminded(task, now);
        }
    }

    private String formatReminder(Task task) {
        return "⏰ <b>Напоминание</b>\n\n" + "⏳ <b>#" + task.getUserTaskNumber()
                + "</b> " + escapeHtml(task.getDescription());
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
