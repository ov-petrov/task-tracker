package com.oleg.demo.bot;

import com.oleg.demo.ai.AiAssistantService;
import com.oleg.demo.interaction.InteractionDirection;
import com.oleg.demo.interaction.UserInteractionLogService;
import com.oleg.demo.task.Task;
import com.oleg.demo.task.TaskService;
import com.oleg.demo.task.TaskStatus;
import java.util.List;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.BotSession;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.AfterBotRegistration;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

@Component
public class TaskTrackerBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {

    private static final String BUTTON_ADD = "➕ Добавить задачу";
    private static final String BUTTON_LIST = "📋 Все задачи";
    private static final String BUTTON_TODO = "⏳ В работе";
    private static final String BUTTON_DONE = "✅ Выполненные";
    private static final String BUTTON_STATS = "📊 Статистика";
    private static final String BUTTON_HELP = "ℹ️ Помощь";

    private final TelegramBotProperties properties;
    private final TaskService taskService;
    private final AiAssistantService aiAssistantService;
    private final UserInteractionLogService interactionLogService;
    private final TelegramMessageSender messageSender;

    public TaskTrackerBot(TelegramBotProperties properties,
                          TaskService taskService,
                          AiAssistantService aiAssistantService,
                          UserInteractionLogService interactionLogService,
                          TelegramMessageSender messageSender) {
        this.properties = properties;
        this.taskService = taskService;
        this.aiAssistantService = aiAssistantService;
        this.interactionLogService = interactionLogService;
        this.messageSender = messageSender;
        validateConfiguration(properties);
    }

    @Override
    public String getBotToken() {
        return properties.token();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @AfterBotRegistration
    public void afterRegistration(BotSession botSession) {
        System.out.println("Бот Telegram зарегистрирован. Активен: " + botSession.isRunning());
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        Long chatId = update.getMessage().getChatId();
        String text = update.getMessage().getText().trim();

        interactionLogService.log(chatId, InteractionDirection.USER, text);
        String response = handleInput(chatId, text);
        interactionLogService.log(chatId, InteractionDirection.BOT, response);
        sendMessage(chatId, response);
    }

    private String handleInput(Long chatId, String text) {
        try {
            if (text.equals("/start")) {
                return """
                        👋 <b>Привет!</b>

                        Я помогу вести список задач прямо в Telegram.
                        Нажми кнопку снизу или используй команду <code>/help</code>.
                        """;
            }

            if (text.equals("/help") || text.equals(BUTTON_HELP)) {
                return """
                        ℹ️ <b>Доступные команды</b>

                        <code>/add &lt;текст&gt;</code> — добавить задачу
                        <code>/ai &lt;запрос&gt;</code> — спросить AI-помощника
                        <code>/list</code> — показать все задачи
                        <code>/pending</code> или <code>/todo</code> — показать активные задачи
                        <code>/done_list</code> — показать выполненные задачи
                        <code>/done &lt;id&gt;</code> — отметить задачу выполненной
                        <code>/delete &lt;id&gt;</code> — удалить задачу
                        <code>/clear</code> или <code>/clear_done</code> — удалить все выполненные задачи
                        <code>/stats</code> — показать статистику

                        ✨ Пример:
                        <code>/add Купить молоко</code>
                        <code>/ai Разбей подготовку деплоя на шаги</code>
                        """;
            }

            if (text.equals(BUTTON_ADD)) {
                return """
                        ➕ <b>Добавление задачи</b>

                        Отправь команду в таком виде:
                        <code>/add Купить молоко</code>
                        """;
            }

            if (text.startsWith("/add ")) {
                Task task = taskService.createTask(chatId, text.substring(5));
                return "✅ <b>Задача добавлена</b>\n\n" + formatTaskLine(task);
            }

            if (text.startsWith("/ai ")) {
                return "🤖 <b>AI-помощник</b>\n\n" + escapeHtml(aiAssistantService.ask(chatId, text.substring(4)));
            }

            if (text.equals("/list") || text.equals(BUTTON_LIST)) {
                return formatTasks(taskService.getAllTasks(chatId), "📋 Все задачи");
            }

            if (text.equals("/pending") || text.equals("/todo") || text.equals(BUTTON_TODO)) {
                return formatTasks(taskService.getPendingTasks(chatId), "⏳ Активные задачи");
            }

            if (text.equals("/done_list") || text.equals(BUTTON_DONE)) {
                return formatTasks(taskService.getDoneTasks(chatId), "✅ Выполненные задачи");
            }

            if (text.startsWith("/done ")) {
                Long taskId = parseTaskId(text.substring(6));
                Task task = taskService.markDone(chatId, taskId);
                return "🎉 <b>Готово!</b>\n\n" + formatTaskLine(task);
            }

            if (text.startsWith("/delete ")) {
                Long taskId = parseTaskId(text.substring(8));
                taskService.deleteTask(chatId, taskId);
                return "🗑️ Задача <b>#" + taskId + "</b> удалена.";
            }

            if (text.equals("/clear") || text.equals("/clear_done")) {
                long deleted = taskService.clearDoneTasks(chatId);
                if (deleted == 0) {
                    return "🧹 Выполненных задач для очистки пока нет.";
                }
                return "🧹 Удалено выполненных задач: <b>" + deleted + "</b>.";
            }

            if (text.equals("/stats") || text.equals(BUTTON_STATS)) {
                return formatStats(taskService.getStats(chatId));
            }

            return """
                    🤔 Не понял команду.

                    Нажми кнопку снизу или открой справку через <code>/help</code>.
                    """;
        } catch (IllegalArgumentException ex) {
            return "⚠️ " + escapeHtml(ex.getMessage());
        } catch (Exception ex) {
            return """
                    ⚠️ Не удалось обработать команду.

                    Попробуй ещё раз через пару секунд.
                    """;
        }
    }

    private String formatTasks(List<Task> tasks, String title) {
        if (tasks.isEmpty()) {
            return title + "\n\nПока пусто ✨";
        }

        StringBuilder builder = new StringBuilder()
                .append("<b>")
                .append(title)
                .append("</b>\n\n");

        for (Task task : tasks) {
            builder.append(formatTaskLine(task)).append('\n');
        }

        return builder.toString().trim();
    }

    private String formatTaskLine(Task task) {
        String icon = task.getStatus() == TaskStatus.DONE ? "✅" : "⏳";
        String line = icon + " <b>#" + task.getUserTaskNumber() + "</b> " + escapeHtml(task.getDescription());
        if (task.getRemindAt() != null && task.getRemindedAt() == null) {
            line += " ⏰";
        }
        return line;
    }

    private String formatStats(TaskService.TaskStats stats) {
        return """
                📊 <b>Статистика</b>

                Всего задач: <b>%d</b>
                В работе: <b>%d</b>
                Выполнено: <b>%d</b>
                """.formatted(stats.total(), stats.pending(), stats.done());
    }

    private Long parseTaskId(String rawValue) {
        try {
            return Long.parseLong(rawValue.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Идентификатор задачи должен быть числом.");
        }
    }

    private void sendMessage(Long chatId, String text) {
        messageSender.sendMessage(chatId, text, buildKeyboard());
    }

    private ReplyKeyboardMarkup buildKeyboard() {
        KeyboardRow firstRow = new KeyboardRow();
        firstRow.add(BUTTON_ADD);
        firstRow.add(BUTTON_LIST);

        KeyboardRow secondRow = new KeyboardRow();
        secondRow.add(BUTTON_TODO);
        secondRow.add(BUTTON_DONE);

        KeyboardRow thirdRow = new KeyboardRow();
        thirdRow.add(BUTTON_STATS);
        thirdRow.add(BUTTON_HELP);

        return ReplyKeyboardMarkup.builder()
                .keyboardRow(firstRow)
                .keyboardRow(secondRow)
                .keyboardRow(thirdRow)
                .resizeKeyboard(true)
                .selective(true)
                .build();
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private void validateConfiguration(TelegramBotProperties properties) {
        if (properties.token() == null || properties.token().isBlank()) {
            throw new IllegalStateException("TELEGRAM_BOT_TOKEN is required.");
        }
    }
}
