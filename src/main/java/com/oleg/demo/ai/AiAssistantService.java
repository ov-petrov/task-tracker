package com.oleg.demo.ai;

import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiAssistantService {

    static final String TASK_ASSISTANT_PROMPT = "TASK_ASSISTANT";

    private static final String FALLBACK_PROMPT = """
            Ты помощник Telegram task tracker. Отвечай по-русски, кратко и практично.
            Помогай разбирать задачи, планировать день, предлагать подзадачи и напоминания.
            """;

    private final AiPromptRepository promptRepository;
    private final AiInteractionRepository interactionRepository;
    private final AiChatGateway aiChatGateway;
    private final AiContextService aiContextService;
    private final Clock clock;

    public AiAssistantService(AiPromptRepository promptRepository,
                              AiInteractionRepository interactionRepository,
                              AiChatGateway aiChatGateway,
                              AiContextService aiContextService,
                              Clock clock) {
        this.promptRepository = promptRepository;
        this.interactionRepository = interactionRepository;
        this.aiChatGateway = aiChatGateway;
        this.aiContextService = aiContextService;
        this.clock = clock;
    }

    @Transactional
    public String ask(Long chatId, String userMessage) {
        String normalizedMessage = userMessage == null ? "" : userMessage.trim();
        if (normalizedMessage.isEmpty()) {
            throw new IllegalArgumentException("AI request must not be empty.");
        }

        String prompt = promptRepository.findByCodeAndActiveTrue(TASK_ASSISTANT_PROMPT)
                .map(AiPrompt::getContent)
                .orElse(FALLBACK_PROMPT);

        String context = aiContextService.buildContext(chatId);
        String response = aiChatGateway.ask(buildSystemPrompt(prompt), context, normalizedMessage);
        interactionRepository.save(new AiInteraction(
                chatId,
                TASK_ASSISTANT_PROMPT,
                normalizedMessage,
                response,
                OffsetDateTime.now(clock)
        ));
        return response;
    }

    private String buildSystemPrompt(String prompt) {
        return prompt + """

                Используй структурный контекст пользователя как источник истины для задач и напоминаний.
                Не выдумывай задачи или напоминания, которых нет в контексте.
                Если данных в контексте не хватает, прямо скажи об этом.
                """;
    }
}
